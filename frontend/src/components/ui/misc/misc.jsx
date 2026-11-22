/** Các mảnh UI nhỏ dùng khắp nơi: Breadcrumb, SectionHeader, ImagePlaceholder, EmptyState, Alert, QuantityStepper, Card. */
import { useState } from "react";
import { Link } from "react-router-dom";
import Icon from "../Icon/Icon";
import styles from "./misc.module.css";
import { seedProductImage } from "../../../utils/productImages";

/** items: [{label, to?}] — phần tử cuối là trang hiện tại */
export function Breadcrumb({ items }) {
  return (
    <nav className={styles.breadcrumb} aria-label="Breadcrumb">
      {items.map((it, i) => {
        const last = i === items.length - 1;
        return (
          <span key={i} className={styles.crumb}>
            {it.to && !last ? <Link to={it.to}>{it.label}</Link> : <span className={last ? styles.current : ""}>{it.label}</span>}
            {!last && <span className={styles.sep}>/</span>}
          </span>
        );
      })}
    </nav>
  );
}

export function SectionHeader({ title, action, actionTo, children }) {
  return (
    <div className={styles.section}>
      <h2 className={`h2 ${styles.sectionTitle}`}>{title}</h2>
      {children}
      {action && actionTo && (
        <Link to={actionTo} className={styles.sectionAction}>
          {action} <Icon name="chevronRight" size={16} />
        </Link>
      )}
    </div>
  );
}

/** Ô ảnh: có `src` thì hiện ảnh, không thì hiện icon giữ chỗ như Figma. */
export function ProductImage({ src, productId, alt = "", size, height, className = "", iconSize = 32 }) {
  const style = size ? { width: size, height: size } : height ? { height } : undefined;
  const image = src || seedProductImage(productId);
  // Ảnh chưa được tải lên (404) thì quay về icon giữ chỗ thay vì hiện ảnh vỡ.
  const [failed, setFailed] = useState(null);
  const showImage = image && failed !== image;
  return (
    <div className={`${styles.image} ${className}`} style={style}>
      {showImage ? <img src={image} alt={alt} onError={() => setFailed(image)} /> : <Icon name="image" size={iconSize} />}
    </div>
  );
}

export function EmptyState({ icon = "info", title, description, action }) {
  return (
    <div className={styles.empty}>
      <span className={styles.emptyIcon}>
        <Icon name={icon} size={32} />
      </span>
      <h3 className="h3">{title}</h3>
      {description && <p className="body-sm text-secondary">{description}</p>}
      {action && <div className={styles.emptyAction}>{action}</div>}
    </div>
  );
}

/** Thông báo inline. tone: info | success | warning | error */
export function Alert({ tone = "info", title, children, action, className = "" }) {
  const icon = { info: "info", success: "check", warning: "alert", error: "x" }[tone];
  return (
    <div className={`${styles.alert} ${styles[`alert_${tone}`]} ${className}`} role={tone === "error" ? "alert" : "status"}>
      <Icon name={icon} size={18} className={styles.alertIcon} />
      <div className={styles.alertBody}>
        {title && <p className={styles.alertTitle}>{title}</p>}
        {children && <div className="body-sm">{children}</div>}
      </div>
      {action}
    </div>
  );
}

export function QuantityStepper({ value, min = 1, max = 99, onChange, disabled }) {
  return (
    <div className={styles.stepper}>
      <button type="button" onClick={() => onChange(value - 1)} disabled={disabled || value <= min} aria-label="Giảm">
        <Icon name="minus" size={16} />
      </button>
      <span>{value}</span>
      <button type="button" onClick={() => onChange(value + 1)} disabled={disabled || value >= max} aria-label="Tăng">
        <Icon name="plus" size={16} />
      </button>
    </div>
  );
}

export function Card({ children, className = "", padding = "lg", as: Tag = "div", ...rest }) {
  return (
    <Tag className={`${styles.card} ${styles[`pad_${padding}`]} ${className}`} {...rest}>
      {children}
    </Tag>
  );
}

/** Pagination 1-based. */
export function Pagination({ page, totalPages, onChange }) {
  if (totalPages <= 1) return null;
  const pages = [];
  for (let i = 1; i <= totalPages; i += 1) {
    if (i === 1 || i === totalPages || Math.abs(i - page) <= 1) pages.push(i);
    else if (pages[pages.length - 1] !== "…") pages.push("…");
  }
  return (
    <nav className={styles.pagination} aria-label="Phân trang">
      <button onClick={() => onChange(page - 1)} disabled={page <= 1} aria-label="Trang trước">
        <Icon name="chevronRight" size={16} style={{ transform: "rotate(180deg)", display: "block" }} />
      </button>
      {pages.map((p, i) =>
        p === "…" ? (
          <span key={`e${i}`}>…</span>
        ) : (
          <button key={p} className={p === page ? styles.pageActive : ""} onClick={() => onChange(p)}>
            {p}
          </button>
        )
      )}
      <button onClick={() => onChange(page + 1)} disabled={page >= totalPages} aria-label="Trang sau">
        <Icon name="chevronRight" size={16} />
      </button>
    </nav>
  );
}

/** Tabs dạng gạch chân. items: [{value, label, count?}] */
export function Tabs({ items, value, onChange }) {
  return (
    <div className={styles.tabs} role="tablist">
      {items.map((t) => (
        <button
          key={t.value}
          role="tab"
          aria-selected={t.value === value}
          className={`${styles.tab} ${t.value === value ? styles.tabActive : ""}`}
          onClick={() => onChange(t.value)}
        >
          {t.label}
          {t.count != null && <span className={styles.tabCount}>{t.count}</span>}
        </button>
      ))}
    </div>
  );
}

/** Chip lọc / gợi ý (Figma: Chip). */
export function Chip({ active, children, onClick, onRemove }) {
  return (
    <button type="button" className={`${styles.chip} ${active ? styles.chipActive : ""}`} onClick={onClick}>
      {children}
      {onRemove && (
        <span
          role="button"
          tabIndex={0}
          className={styles.chipRemove}
          onClick={(e) => {
            e.stopPropagation();
            onRemove();
          }}
          onKeyDown={(e) => e.key === "Enter" && onRemove()}
          aria-label="Bỏ"
        >
          <Icon name="x" size={14} />
        </span>
      )}
    </button>
  );
}
