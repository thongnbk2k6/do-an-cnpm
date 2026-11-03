import { useId } from 'react';
import styles from './Input.module.css';

/** Figma "Input": ô nhập có label; lỗi hiển thị ngay dưới ô. `multiline` để thành textarea. */
export default function Input({ label, error, multiline = false, className = '', ...props }) {
  const id = useId();
  const errorId = `${id}-error`;
  const Field = multiline ? 'textarea' : 'input';
  return (
    <div className={`${styles.wrapper} ${className}`}>
      {label && <label htmlFor={id} className={styles.label}>{label}</label>}
      <Field
        id={id}
        className={`${styles.field} ${error ? styles.invalid : ''}`}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        {...props}
      />
      {error && <p id={errorId} className={styles.error}>{error}</p>}
    </div>
  );
}
