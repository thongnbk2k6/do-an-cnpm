import { Link } from 'react-router-dom';
import styles from './Button.module.css';

/**
 * Figma "Button": primary = hành động chính, secondary = hành động phụ, ghost = link/hành động nhẹ.
 * Truyền `to` để render thành link điều hướng.
 */
export default function Button({ variant = 'primary', block = false, to, className = '', children, ...props }) {
  const classes = [styles.button, styles[variant], block && styles.block, className].filter(Boolean).join(' ');
  if (to) {
    return <Link to={to} className={classes} {...props}>{children}</Link>;
  }
  return <button type="button" className={classes} {...props}>{children}</button>;
}
