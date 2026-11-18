import Icon from "../Icon/Icon";
import styles from "./Badge.module.css";

const ICON = { success: "check", warning: "alert", error: "x", info: "info" };

/** Badge trạng thái (Figma: Badge). status: success | warning | error | neutral | info */
export default function Badge({ status = "neutral", children, icon = true, className = "" }) {
  const name = icon ? ICON[status] : null;
  return (
    <span className={`${styles.badge} ${styles[status]} ${className}`}>
      {name && <Icon name={name} size={14} />}
      {children}
    </span>
  );
}
