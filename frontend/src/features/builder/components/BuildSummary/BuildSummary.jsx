import Icon from "../../../../components/ui/Icon/Icon";
import { formatVnd } from "../../../../utils/format";
import { requiredPsuWatts } from "../../compatibility";
import styles from "./BuildSummary.module.css";

/** Thanh tiến độ ngân sách / công suất. */
export function Meter({ label, value, max, valueText, hint, tone = "primary" }) {
  const pct = max ? Math.min(100, Math.round((value / max) * 100)) : 0;
  return (
    <div className={styles.meter}>
      <div className={styles.meterHead}>
        <span>{label}</span>
        <strong>{valueText}</strong>
      </div>
      <div className={styles.track}>
        <div className={`${styles.fill} ${styles[tone]}`} style={{ width: `${pct}%` }} />
      </div>
      {hint && <p className={styles.hint}>{hint}</p>}
    </div>
  );
}

/** Tóm tắt build (cột phải BLD-01 / BLD-03): lỗi/cảnh báo, ngân sách, công suất, tổng, actions. */
export default function BuildSummary({ build, onEditBudget, children, title = "Tóm tắt build" }) {
  const { errors, warnings, missingRequired, total, targetBudget, wattage, psuWattage, selected } = build;
  const issues = [...errors, ...warnings];
  const over = targetBudget && total > targetBudget;
  return (
    <aside className={styles.card}>
      <h2 className="h3">{title}</h2>

      {issues.length > 0 ? (
        <div className={`${styles.issues} ${errors.length ? styles.issuesError : styles.issuesWarn}`}>
          <p className={styles.issueTitle}>
            <Icon name={errors.length ? "x" : "alert"} size={16} />
            {errors.length > 0 && `${errors.length} lỗi chặn`}
            {errors.length > 0 && warnings.length > 0 && " · "}
            {warnings.length > 0 && `${warnings.length} cảnh báo`}
          </p>
          <ul>
            {issues.map((s) => (
              <li key={s.category}>
                <a href={`#slot-${s.category}`}>
                  {s.meta.short}: {s.message}
                </a>
              </li>
            ))}
          </ul>
        </div>
      ) : Object.keys(selected).length ? (
        <div className={`${styles.issues} ${styles.issuesOk}`}>
          <p className={styles.issueTitle}>
            <Icon name="check" size={16} /> Các linh kiện tương thích
          </p>
        </div>
      ) : null}

      <Meter
        label="Ngân sách"
        value={total}
        max={targetBudget || total || 1}
        tone={over ? "error" : "primary"}
        valueText={targetBudget ? `${formatVnd(total)} / ${formatVnd(targetBudget)}` : formatVnd(total)}
        hint={
          <button className={styles.linkBtn} onClick={onEditBudget}>
            {targetBudget ? (over ? `Vượt ${formatVnd(total - targetBudget)}` : `Còn ${formatVnd(targetBudget - total)}`) + " · chỉnh ngân sách ✎" : "Đặt ngân sách ✎"}
          </button>
        }
      />
      <Meter
        label="Công suất ước tính"
        value={wattage}
        max={psuWattage || Math.max(wattage, 1)}
        tone={psuWattage && requiredPsuWatts(wattage) > psuWattage ? "warning" : "success"}
        valueText={`${wattage}W${psuWattage ? ` / nguồn ${psuWattage}W` : ""}`}
        hint={`Đã cộng hệ số an toàn 20%${selected.GPU ? "" : " · chưa tính VGA"}`}
      />

      <div className={styles.total}>
        <span>Tổng tạm tính</span>
        <strong>{formatVnd(total)}</strong>
      </div>
      {missingRequired.length > 0 && <p className={styles.missing}>Còn thiếu: {missingRequired.map((s) => s.meta.short).join(", ")}</p>}
      {children}
    </aside>
  );
}
