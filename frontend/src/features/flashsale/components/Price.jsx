import { formatVnd } from "../../../utils/format";
import { displayPrice } from "../pricing";

/** Gi? tham kh?o theo s? su?t hi?n c?n, ch?a t?nh gi?i h?n ?? mua c?a kh?ch. */
export default function Price({ product }) {
  const { price, originalPrice, sale } = displayPrice(product);
  return <span>{sale && <del className="caption text-tertiary">{formatVnd(originalPrice)} </del>}
    <strong>{formatVnd(price)}</strong></span>;
}
