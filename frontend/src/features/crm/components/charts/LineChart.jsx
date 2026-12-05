import { useEffect, useMemo, useRef, useState } from "react";
import styles from "./charts.module.css";

const HEIGHT = 240;
const PAD = { top: 12, right: 72, bottom: 24, left: 36 };

/** Mốc trục y "đẹp": 0, 1, 2, 5, 10, 20, 50… (tối đa ~5 vạch). */
function niceTicks(max) {
  if (max <= 0) return [0, 1];
  const raw = max / 4;
  const pow = 10 ** Math.floor(Math.log10(raw));
  const step = [1, 2, 5, 10].map((m) => m * pow).find((s) => s >= raw);
  const ticks = [];
  for (let v = 0; v <= max + step / 2; v += step) ticks.push(v);
  if (ticks[ticks.length - 1] < max) ticks.push(ticks[ticks.length - 1] + step);
  return ticks;
}

/** Nhãn cuối đường: đẩy cách nhau tối thiểu 13px để không chồng lên nhau. */
function spreadLabels(items, min = 13) {
  const sorted = [...items].sort((a, b) => a.y - b.y);
  for (let i = 1; i < sorted.length; i++) {
    if (sorted[i].y - sorted[i - 1].y < min) sorted[i].y = sorted[i - 1].y + min;
  }
  return sorted;
}

/**
 * Biểu đồ đường nhiều series, một trục y. Có crosshair + tooltip khi rê chuột, nhãn tên ở cuối mỗi đường,
 * chú thích phía trên và nút xem dạng bảng (độ tương phản của vài màu < 3:1 nên phải có chữ / bảng đi kèm).
 * data: [{ [xKey]: "yyyy-MM-dd", ...values }], series: [{ key, label }] (≤ 4, màu theo thứ tự cố định).
 */
export default function LineChart({ data, series, xKey = "day", formatX = (x) => x, extraColumns = [] }) {
  const wrapRef = useRef(null);
  const [width, setWidth] = useState(640);
  const [hover, setHover] = useState(null);
  const [asTable, setAsTable] = useState(false);

  useEffect(() => {
    const el = wrapRef.current;
    if (!el) return undefined;
    const ro = new ResizeObserver(([entry]) => setWidth(Math.max(320, entry.contentRect.width)));
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const { ticks, x, y, paths, labels } = useMemo(() => {
    const max = Math.max(0, ...data.flatMap((d) => series.map((s) => d[s.key] || 0)));
    const t = niceTicks(max);
    const top = t[t.length - 1] || 1;
    const innerW = width - PAD.left - PAD.right;
    const innerH = HEIGHT - PAD.top - PAD.bottom;
    const xf = (i) => PAD.left + (data.length <= 1 ? innerW / 2 : (i / (data.length - 1)) * innerW);
    const yf = (v) => PAD.top + innerH - (v / top) * innerH;
    const p = series.map((s) => data.map((d, i) => `${i ? "L" : "M"}${xf(i).toFixed(1)},${yf(d[s.key] || 0).toFixed(1)}`).join(""));
    const last = data[data.length - 1] || {};
    const l = spreadLabels(series.map((s, i) => ({ key: s.key, label: s.label, idx: i, y: yf(last[s.key] || 0) + 4 })));
    return { ticks: t, x: xf, y: yf, paths: p, labels: l };
  }, [data, series, width]);

  const xLabelEvery = Math.max(1, Math.ceil(data.length / 6));
  const onMove = (e) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const px = e.clientX - rect.left;
    const innerW = width - PAD.left - PAD.right;
    const i = Math.round(((px - PAD.left) / innerW) * (data.length - 1));
    setHover(Math.min(data.length - 1, Math.max(0, i)));
  };
  const hovered = hover == null ? null : data[hover];

  return (
    <div className={styles.root} ref={wrapRef}>
      <div className={styles.head}>
        <ul className={styles.legend}>
          {series.map((s, i) => (
            <li key={s.key}>
              <span className={styles.swatch} style={{ background: `var(--series-${i + 1})` }} />
              {s.label}
            </li>
          ))}
        </ul>
        <button type="button" className={styles.toggle} onClick={() => setAsTable((v) => !v)}>
          {asTable ? "Xem biểu đồ" : "Xem dạng bảng"}
        </button>
      </div>

      {asTable ? (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Ngày</th>
                {[...series, ...extraColumns].map((s) => (
                  <th key={s.key}>{s.label}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {[...data].reverse().map((d) => (
                <tr key={d[xKey]}>
                  <td>{formatX(d[xKey])}</td>
                  {[...series, ...extraColumns].map((s) => (
                    <td key={s.key}>{d[s.key] || 0}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <>
          <svg
            className={styles.svg}
            width={width}
            height={HEIGHT}
            role="img"
            aria-label={`Biểu đồ đường: ${series.map((s) => s.label).join(", ")} theo ngày`}
            onMouseMove={onMove}
            onMouseLeave={() => setHover(null)}
          >
            {ticks.map((t) => (
              <g key={t}>
                <line className={styles.gridLine} x1={PAD.left} x2={width - PAD.right} y1={y(t)} y2={y(t)} />
                <text className={styles.axisText} x={PAD.left - 6} y={y(t) + 4} textAnchor="end">
                  {t}
                </text>
              </g>
            ))}
            {data.map((d, i) =>
              i % xLabelEvery === 0 || i === data.length - 1 ? (
                <text key={d[xKey]} className={styles.axisText} x={x(i)} y={HEIGHT - 6} textAnchor="middle">
                  {formatX(d[xKey])}
                </text>
              ) : null
            )}
            {paths.map((p, i) => (
              <path key={series[i].key} d={p} className={styles.line} stroke={`var(--series-${i + 1})`} />
            ))}
            {labels.map((l) => (
              <text key={l.key} className={styles.endLabel} x={width - PAD.right + 8} y={l.y}>
                {l.label}
              </text>
            ))}
            {hovered && (
              <g>
                <line className={styles.crosshair} x1={x(hover)} x2={x(hover)} y1={PAD.top} y2={HEIGHT - PAD.bottom} />
                {series.map((s, i) => (
                  <circle key={s.key} className={styles.dot} cx={x(hover)} cy={y(hovered[s.key] || 0)} r={4.5} fill={`var(--series-${i + 1})`} />
                ))}
              </g>
            )}
          </svg>
          {hovered && (
            <div
              className={styles.tooltip}
              style={x(hover) > width / 2 ? { right: width - x(hover) + 12 } : { left: x(hover) + 12 }}
            >
              <strong>{formatX(hovered[xKey])}</strong>
              {series.map((s, i) => (
                <div key={s.key} className={styles.tipRow}>
                  <span className={styles.swatch} style={{ background: `var(--series-${i + 1})` }} />
                  <span>{s.label}</span>
                  <span>{hovered[s.key] || 0}</span>
                </div>
              ))}
              {extraColumns.map((s) => (
                <div key={s.key} className={styles.tipRow}>
                  <span />
                  <span>{s.label}</span>
                  <span>{hovered[s.key] || 0}</span>
                </div>
              ))}
            </div>
          )}
        </>
      )}
    </div>
  );
}
