import { Link } from "react-router-dom";
import Icon from "../Icon/Icon";
import Spinner from "../Spinner/Spinner";
import styles from "./Button.module.css";

/**
 * Button theo Figma (UI Component › Button).
 * variant: primary | secondary | ghost | outline (viền đỏ) | danger
 * size: sm | md | lg
 * Truyền `to` để render thành <Link>.
 */
export default function Button({
  variant = "primary",
  size = "md",
  icon,
  iconOnly = false,
  iconRight,
  loading = false,
  block = false,
  to,
  className = "",
  children,
  disabled,
  type = "button",
  ...rest
}) {
  const cls = [styles.btn, styles[variant], styles[size], iconOnly ? styles.iconOnly : "", block ? styles.block : "", className].join(" ");
  const iconSize = size === "sm" ? 14 : 18;
  const content = (
    <>
      {loading ? <Spinner size={iconSize} /> : icon ? <Icon name={icon} size={iconSize} /> : null}
      {children != null && <span>{children}</span>}
      {iconRight && !loading ? <Icon name={iconRight} size={iconSize} /> : null}
    </>
  );
  if (to) {
    return (
      <Link to={to} className={cls} {...rest}>
        {content}
      </Link>
    );
  }
  return (
    <button type={type} className={cls} disabled={disabled || loading} {...rest}>
      {content}
    </button>
  );
}
