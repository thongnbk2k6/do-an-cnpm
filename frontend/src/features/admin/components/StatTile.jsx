import styles from "./admin.module.css";

/** Figma: Stat Tile (19:148). */
export default function StatTile({ label, value, delta, warn = false }) {
  return (
    <div className={styles.tile}>
      <span className={styles.tileLabel}>{label}</span>
      <span className={styles.tileValue}>{value}</span>
      {delta && <span className={`${styles.tileDelta} ${warn ? styles.tileDeltaWarn : ""}`}>{delta}</span>}
    </div>
  );
}
