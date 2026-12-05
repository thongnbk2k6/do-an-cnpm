import styles from "./charts.module.css";

/**
 * Thanh ngang một màu (độ lớn), nhãn bên trái, giá trị ghi rõ bên phải. Không cần chú thích: một series.
 * items: [{ key, label, value, note? }]; max: giá trị ứng với thanh đầy (mặc định = lớn nhất).
 */
export default function HBarList({ items, max, ariaLabel }) {
  const top = Math.max(1, max ?? Math.max(0, ...items.map((i) => i.value)));
  return (
    <ul className={`${styles.root} ${styles.bars}`} aria-label={ariaLabel}>
      {items.map((i) => (
        <li key={i.key} className={styles.barRow} title={`${i.label}: ${i.value}${i.note ? ` (${i.note})` : ""}`}>
          <span className={styles.barLabel}>{i.label}</span>
          <span className={styles.barTrack}>
            <span className={styles.barFill} style={{ width: `${(i.value / top) * 100}%`, display: "block" }} />
          </span>
          <span className={styles.barValue}>
            {i.value}
            {i.note && <small>{i.note}</small>}
          </span>
        </li>
      ))}
    </ul>
  );
}
