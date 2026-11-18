import { forwardRef, useId, useState } from "react";
import Icon from "../Icon/Icon";
import styles from "./Input.module.css";

/** Input có label (Figma: UI Component › Input). Hỗ trợ error/hint, icon trái, toggle hiện mật khẩu. */
const Input = forwardRef(function Input({ label, error, hint, icon, type = "text", className = "", required, ...rest }, ref) {
  const id = useId();
  const [show, setShow] = useState(false);
  const isPassword = type === "password";
  return (
    <div className={`${styles.field} ${className}`}>
      {label && (
        <label htmlFor={id} className={styles.label}>
          {label}
          {required && <span className={styles.required}> *</span>}
        </label>
      )}
      <div className={`${styles.control} ${error ? styles.invalid : ""}`}>
        {icon && <Icon name={icon} size={18} className={styles.leading} />}
        <input
          id={id}
          ref={ref}
          type={isPassword && show ? "text" : type}
          className={styles.input}
          aria-invalid={!!error}
          required={required}
          {...rest}
        />
        {isPassword && (
          <button type="button" className={styles.toggle} onClick={() => setShow((s) => !s)} aria-label={show ? "Ẩn mật khẩu" : "Hiện mật khẩu"}>
            <Icon name="eye" size={18} />
          </button>
        )}
      </div>
      {error ? <p className={styles.error}>{error}</p> : hint ? <p className={styles.hint}>{hint}</p> : null}
    </div>
  );
});

export default Input;

export const Select = forwardRef(function Select({ label, error, options = [], placeholder, className = "", required, ...rest }, ref) {
  const id = useId();
  return (
    <div className={`${styles.field} ${className}`}>
      {label && (
        <label htmlFor={id} className={styles.label}>
          {label}
          {required && <span className={styles.required}> *</span>}
        </label>
      )}
      <div className={`${styles.control} ${error ? styles.invalid : ""}`}>
        <select id={id} ref={ref} className={styles.input} required={required} {...rest}>
          {placeholder && <option value="">{placeholder}</option>}
          {options.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </div>
      {error && <p className={styles.error}>{error}</p>}
    </div>
  );
});

export const Textarea = forwardRef(function Textarea({ label, error, className = "", ...rest }, ref) {
  const id = useId();
  return (
    <div className={`${styles.field} ${className}`}>
      {label && (
        <label htmlFor={id} className={styles.label}>
          {label}
        </label>
      )}
      <div className={`${styles.control} ${error ? styles.invalid : ""}`}>
        <textarea id={id} ref={ref} className={`${styles.input} ${styles.textarea}`} {...rest} />
      </div>
      {error && <p className={styles.error}>{error}</p>}
    </div>
  );
});
