import { createContext, useCallback, useContext, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Icon from "../Icon/Icon";
import styles from "./Toast.module.css";

const ToastContext = createContext(null);
let nextId = 1;

/**
 * const toast = useToast();
 * toast.success("Đã thêm vào giỏ", { action: { label: "Xem giỏ", to: "/cart" } });
 */
export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);

  const dismiss = useCallback((id) => setToasts((list) => list.filter((t) => t.id !== id)), []);

  const show = useCallback(
    (tone, message, { description, action, duration = 3500 } = {}) => {
      const id = nextId++;
      setToasts((list) => [...list, { id, tone, message, description, action }]);
      if (duration) setTimeout(() => dismiss(id), duration);
      return id;
    },
    [dismiss]
  );

  const api = useMemo(
    () => ({
      success: (m, o) => show("success", m, o),
      error: (m, o) => show("error", m, o),
      warning: (m, o) => show("warning", m, o),
      info: (m, o) => show("info", m, o),
      dismiss,
    }),
    [show, dismiss]
  );

  const icon = { success: "check", error: "x", warning: "alert", info: "info" };

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className={styles.stack} aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`${styles.toast} ${styles[t.tone]}`}>
            <span className={styles.icon}>
              <Icon name={icon[t.tone]} size={16} />
            </span>
            <div className={styles.body}>
              <p className={styles.message}>{t.message}</p>
              {t.description && <p className={styles.description}>{t.description}</p>}
            </div>
            {t.action && (
              <Link to={t.action.to} className={styles.action} onClick={() => dismiss(t.id)}>
                {t.action.label}
              </Link>
            )}
            <button className={styles.close} onClick={() => dismiss(t.id)} aria-label="Đóng">
              <Icon name="x" size={16} />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export const useToast = () => useContext(ToastContext);
