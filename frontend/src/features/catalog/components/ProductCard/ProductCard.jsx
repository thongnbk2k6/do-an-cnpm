import { Link } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Spinner from "../../../../components/ui/Spinner/Spinner";
import { ProductImage } from "../../../../components/ui/misc/misc";
import { formatVnd, specSummary } from "../../../../utils/format";
import { useAddToCart } from "../../../cart/hooks/useCart";
import { useAddToBuild } from "../../../builder/hooks/useBuilder";
import { isBuildCategory } from "../../../../utils/constants";
import styles from "./ProductCard.module.css";

/**
 * Card sản phẩm (Figma: Product Card / GearVN 50:98).
 * product = ProductResponse của backend. `originalPrice`, `rating`, `reviewCount` là optional (backend chưa có).
 */
export default function ProductCard({ product }) {
  const cart = useAddToCart();
  const build = useAddToBuild();
  const outOfStock = product.availableQuantity <= 0;
  const discount = product.originalPrice > product.price ? Math.round((1 - product.price / product.originalPrice) * 100) : 0;

  return (
    <article className={styles.card}>
      <Link to={`/products/${product.id}`} className={styles.media}>
        <ProductImage src={product.imageUrl} alt={product.name} height={180} />
        {outOfStock && <span className={styles.soldOut}>Hết hàng</span>}
      </Link>
      <p className={styles.brand}>{product.brand}</p>
      <Link to={`/products/${product.id}`} className={styles.name} title={product.name}>
        {product.name}
      </Link>
      <div className={styles.specs}>{specSummary(product) || "—"}</div>
      {discount > 0 && <p className={styles.oldPrice}>{formatVnd(product.originalPrice)}</p>}
      <div className={styles.priceRow}>
        <span className={styles.price}>{formatVnd(product.price)}</span>
        {discount > 0 && <span className={styles.discount}>-{discount}%</span>}
      </div>
      {product.rating != null && (
        <p className={styles.rating}>
          <span>★ {product.rating}</span> ({product.reviewCount || 0} đánh giá)
        </p>
      )}
      <div className={styles.actions}>
        {isBuildCategory(product.category) ? (
          <button className={styles.addBuild} onClick={() => build.add(product)} disabled={build.isPending && build.pendingId === product.id}>
            {build.isPending && build.pendingId === product.id ? <Spinner size={14} /> : <Icon name="plus" size={14} />}
            Thêm vào build
          </button>
        ) : (
          <button className={styles.addBuild} onClick={() => cart.add(product.id)} disabled={outOfStock || (cart.isPending && cart.pendingId === product.id)}>
            {cart.isPending && cart.pendingId === product.id ? <Spinner size={14} /> : <Icon name="cart" size={14} />}
            Thêm vào giỏ
          </button>
        )}
        <button
          className={styles.cartBtn}
          onClick={() => cart.add(product.id)}
          disabled={outOfStock || (cart.isPending && cart.pendingId === product.id)}
          aria-label="Thêm vào giỏ hàng"
          title={outOfStock ? "Sản phẩm tạm hết hàng" : "Thêm vào giỏ hàng"}
        >
          <Icon name="cart" size={16} />
        </button>
      </div>
    </article>
  );
}

export function ProductGrid({ products, columns = 5 }) {
  return (
    <div className={styles.grid} style={{ "--cols": columns }}>
      {products.map((p) => (
        <ProductCard key={p.id} product={p} />
      ))}
    </div>
  );
}
