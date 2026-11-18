import styles from "./Spinner.module.css";

export default function Spinner({ size = 20, className = "" }) {
  return <span className={`${styles.spinner} ${className}`} style={{ width: size, height: size }} role="status" aria-label="Đang tải" />;
}

export function PageLoader({ label = "Đang tải..." }) {
  return (
    <div className={styles.page}>
      <Spinner size={28} />
      <span>{label}</span>
    </div>
  );
}
