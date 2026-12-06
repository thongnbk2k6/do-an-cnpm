import { Link } from "react-router-dom";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { ProductImage } from "../../../../components/ui/misc/misc";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { formatVnd, specSummary } from "../../../../utils/format";
import { useAddToCart } from "../../../cart/hooks/useCart";
import { useAddToBuild } from "../../../builder/hooks/useBuilder";
import { isBuildCategory } from "../../../../utils/constants";
import { compareStore, useCompare, MAX_COMPARE } from "../../compareStore";
import { displayPrice } from "../../../flashsale/pricing";
import { SaleTag } from "../../../flashsale/components/FlashSale";
import styles from "./ProductRow.module.css";

/** Dạng danh sách của CUS-02 (toggle list view) — có ô chọn so sánh. */
export default function ProductRow({ product }) {
  const cart = useAddToCart();
  const build = useAddToBuild();
  const compare = useCompare();
  const toast = useToast();
  const inCompare = compare.some((c) => c.id === product.id);
  const outOfStock = product.availableQuantity <= 0;
  const { price, originalPrice, sale } = displayPrice(product);

  const toggleCompare = () => {
    const r = compareStore.toggle(product);
    if (r === "full") toast.warning(`Chỉ so sánh tối đa ${MAX_COMPARE} sản phẩm`);
    if (r === "category-mismatch") toast.warning("Chỉ so sánh các sản phẩm cùng danh mục");
  };

  return (
    <article className={styles.row}>
      <Link to={`/products/${product.id}`}>
        <ProductImage src={product.imageUrl} alt={product.name} size={112} />
      </Link>
      <div className={styles.info}>
        <p className="caption text-tertiary">
          {product.brand} · {product.sku}
        </p>
        <Link to={`/products/${product.id}`} className={styles.name}>
          {product.name}
        </Link>
        <p className="body-sm text-secondary">{specSummary(product)}</p>
        <div className={styles.meta}>
          {outOfStock ? <Badge status="error">Hết hàng</Badge> : <Badge status="success">Còn {product.availableQuantity}</Badge>}
          <Checkbox label="So sánh" checked={inCompare} onChange={toggleCompare} />
        </div>
      </div>
      <div className={styles.side}>
        {sale && <SaleTag label={`${sale.badgeText || "FLASH SALE"} -${sale.discountPercent}%`} />}
        <span className={`${styles.price} ${sale ? styles.salePrice : ""}`}>{formatVnd(price)}</span>
        {sale && <span className={styles.oldPrice}>{formatVnd(originalPrice)}</span>}
        {isBuildCategory(product.category) && (
          <Button variant="outline" size="sm" icon="plus" onClick={() => build.add(product)} loading={build.isPending && build.pendingId === product.id}>
            Thêm vào build
          </Button>
        )}
        <Button size="sm" icon="cart" onClick={() => cart.add(product.id)} disabled={outOfStock}>
          Thêm vào giỏ
        </Button>
      </div>
    </article>
  );
}
