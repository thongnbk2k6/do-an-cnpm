import Icon from "../Icon/Icon";
import styles from "./Checkbox.module.css";

/** Checkbox + nhãn + số lượng (Figma: Filter Option). Dùng `type="radio"` cho lựa chọn đơn. */
export default function Checkbox({ label, count, checked, onChange, type = "checkbox", name, value, disabled, className = "" }) {
  return (
    <label className={`${styles.option} ${disabled ? styles.disabled : ""} ${className}`}>
      <input
        type={type}
        className="sr-only"
        checked={!!checked}
        onChange={onChange}
        name={name}
        value={value}
        disabled={disabled}
      />
      <span className={`${styles.box} ${type === "radio" ? styles.radio : ""} ${checked ? styles.checked : ""}`}>
        {checked && type !== "radio" && <Icon name="check" size={14} />}
      </span>
      {label != null && <span className={styles.label}>{label}</span>}
      {count != null && <span className={styles.count}>({count})</span>}
    </label>
  );
}
