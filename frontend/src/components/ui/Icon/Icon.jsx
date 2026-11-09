import { icons } from "./icons";

/**
 * <Icon name="cart" size={18} />  — màu lấy theo `color` của phần tử cha (currentColor).
 */
export default function Icon({ name, size = 24, className, title, ...rest }) {
  const Svg = icons[name];
  if (!Svg) return null;
  return (
    <Svg
      width={size}
      height={size}
      className={className}
      aria-hidden={title ? undefined : true}
      role={title ? "img" : undefined}
      style={{ flexShrink: 0, display: "block" }}
      {...rest}
    >
      {title ? <title>{title}</title> : null}
    </Svg>
  );
}
