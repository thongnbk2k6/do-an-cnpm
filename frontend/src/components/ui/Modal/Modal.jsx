import { useEffect } from "react";
import { createPortal } from "react-dom";
import Icon from "../Icon/Icon";
import styles from "./Modal.module.css";

function useEscape(open, onClose) {
  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => e.key === "Escape" && onClose?.();
    document.addEventListener("keydown", onKey);
    const prev = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = prev;
    };
  }, [open, onClose]);
}

/** Modal giữa màn hình. `footer` là vùng nút hành động. */
export default function Modal({ open, onClose, title, icon, tone, children, footer, width = 480 }) {
  useEscape(open, onClose);
  if (!open) return null;
  return createPortal(
    <div className={styles.overlay} onMouseDown={(e) => e.target === e.currentTarget && onClose?.()}>
      <div className={styles.modal} style={{ maxWidth: width }} role="dialog" aria-modal="true" aria-label={title}>
        <div className={styles.header}>
          {icon && (
            <span className={`${styles.icon} ${tone ? styles[tone] : ""}`}>
              <Icon name={icon} size={20} />
            </span>
          )}
          <h2 className={`h3 ${styles.title}`}>{title}</h2>
          {onClose && (
            <button className={styles.close} onClick={onClose} aria-label="Đóng">
              <Icon name="x" size={20} />
            </button>
          )}
        </div>
        <div className={styles.body}>{children}</div>
        {footer && <div className={styles.footer}>{footer}</div>}
      </div>
    </div>,
    document.body
  );
}

/** Drawer trượt từ phải (BLD-01 Component Selector). */
export function Drawer({ open, onClose, title, subtitle, children, footer, width = 560 }) {
  useEscape(open, onClose);
  if (!open) return null;
  return createPortal(
    <div className={styles.overlay} onMouseDown={(e) => e.target === e.currentTarget && onClose?.()}>
      <aside className={styles.drawer} style={{ width }} role="dialog" aria-modal="true" aria-label={title}>
        <div className={`${styles.header} ${styles.drawerHeader}`}>
          <div className={styles.title}>
            <h2 className="h3">{title}</h2>
            {subtitle && <p className="body-sm text-secondary">{subtitle}</p>}
          </div>
          <button className={styles.close} onClick={onClose} aria-label="Đóng">
            <Icon name="x" size={20} />
          </button>
        </div>
        <div className={styles.drawerBody}>{children}</div>
        {footer && <div className={`${styles.footer} ${styles.drawerFooter}`}>{footer}</div>}
      </aside>
    </div>,
    document.body
  );
}
