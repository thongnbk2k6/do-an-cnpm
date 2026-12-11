import { useEffect, useMemo, useRef } from "react";
import { Link, useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { Breadcrumb, Card, EmptyState, ProductImage, QuantityStepper } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useAuth } from "../../../auth/AuthContext";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import { CATEGORY_META } from "../../../../utils/constants";
import { formatVnd, specSummary } from "../../../../utils/format";
import { SaleTag } from "../../../flashsale/components/FlashSale";
import { useCart, useRemoveCartItem, useUpdateCartItem } from "../../hooks/useCart";
import OrderSummary, { SecureNote } from "../../components/OrderSummary/OrderSummary";
import { useCartSelection } from "../../cartSelection";
import styles from "./CartPage.module.css";

const PRICE_KEY = "smartpc-cart-prices";

/** Nhớ giá lúc thêm vào giỏ để cảnh báo "Giá vừa tăng" (backend CartResponse chưa có giá cũ). */
function usePriceMemory(items) {
  const memory = useRef(null);
  if (memory.current === null) {
    try {
      memory.current = JSON.parse(localStorage.getItem(PRICE_KEY) || "{}");
    } catch {
      memory.current = {};
    }
  }
  const changes = useMemo(() => {
    const c = {};
    (items || []).forEach((i) => {
      const old = memory.current[i.productId];
      if (old && old !== i.price) c[i.productId] = old;
    });
    return c;
  }, [items]);
  useEffect(() => {
    if (!items) return;
    const next = {};
    items.forEach((i) => (next[i.productId] = memory.current[i.productId] || i.price));
    try {
      localStorage.setItem(PRICE_KEY, JSON.stringify(next));
    } catch {
      /* ignore */
    }
  }, [items]);
  return changes;
}

/**
 * Flash sale của một dòng giỏ: backend đã tính `price` là giá sale nếu được áp.
 * reason SOLD_OUT / LIMIT_REACHED -> dòng tính giá thường, giải thích cho khách.
 */
function FlashSaleLine({ item }) {
  const fs = item.flashSale;
  if (!fs) return null;
  if (!fs.reason)
    return (
      <p className={styles.flashLine}>
        <SaleTag label={fs.badgeText} />
        <span className={styles.flashOld}>{formatVnd(item.originalPrice)}</span>
        <strong className={styles.flashPrice}>{formatVnd(item.price)}</strong>
        <span className="caption text-tertiary">-{fs.discountPercent}%</span>
      </p>
    );
  return (
    <Badge status="warning">
      {fs.reason === "LIMIT_REACHED"
        ? `Giá flash sale chỉ áp tối đa ${fs.perCustomerLimit} sản phẩm/khách – dòng này tính giá thường`
        : fs.remaining > 0
          ? `Flash sale chỉ còn ${fs.remaining} suất – giảm số lượng để được giá sale`
          : "Flash sale đã hết suất – dòng này tính giá thường"}
    </Badge>
  );
}

/** CRT-01 Giỏ hàng (Default / Empty). */
export default function CartPage() {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const { data: cart, isLoading } = useCart();
  const { data: products = [] } = useAllProducts();
  const update = useUpdateCartItem();
  const remove = useRemoveCartItem();
  const priceChanges = usePriceMemory(cart?.items);
  const selection = useCartSelection(cart?.items);

  if (!isAuthenticated)
    return (
      <div className={styles.page}>
        <Card>
          <EmptyState
            icon="cart"
            title="Đăng nhập để xem giỏ hàng"
            description="Giỏ hàng được lưu theo tài khoản để bạn tiếp tục trên mọi thiết bị."
            action={
              <>
                <Button to="/login?redirect=%2Fcart">Đăng nhập</Button>
                <Button variant="secondary" to="/products">
                  Tiếp tục mua sắm
                </Button>
              </>
            }
          />
        </Card>
      </div>
    );
  if (isLoading) return <PageLoader />;

  const items = cart?.items || [];
  const count = items.reduce((s, i) => s + i.quantity, 0);
  const byId = Object.fromEntries(products.map((p) => [p.id, p]));
  const unavailable = items.filter((i) => !i.available);
  const selectable = items.filter((i) => i.available);
  const { checkout } = selection;
  const allSelected = selectable.length > 0 && selectable.every((i) => selection.isSelected(i.productId));

  if (!items.length)
    return (
      <div className={styles.page}>
        <Breadcrumb items={[{ label: "Trang chủ", to: "/" }, { label: "Giỏ hàng" }]} />
        <h1 className="h1">Giỏ hàng</h1>
        <Card>
          <EmptyState
            icon="cart"
            title="Giỏ hàng của bạn đang trống"
            description="Bắt đầu với một cấu hình hoàn chỉnh hoặc chọn từng linh kiện."
            action={
              <>
                <Button to="/builder" icon="cpu">
                  Build PC ngay
                </Button>
                <Button variant="secondary" to="/products">
                  Xem linh kiện
                </Button>
              </>
            }
          />
        </Card>
      </div>
    );

  return (
    <div className={styles.page}>
      <Breadcrumb items={[{ label: "Trang chủ", to: "/" }, { label: "Giỏ hàng" }]} />
      <h1 className="h1">Giỏ hàng ({count} sản phẩm)</h1>
      <div className={styles.layout}>
        <div className={styles.groups}>
          <section className={styles.group}>
            <header className={styles.groupHead}>
              <Checkbox
                label={`Chọn tất cả (${selectable.length})`}
                checked={allSelected}
                disabled={!selectable.length}
                onChange={() => selection.setAll(!allSelected)}
              />
              {unavailable.length > 0 && <Badge status="error">{unavailable.length} sản phẩm không đủ hàng</Badge>}
            </header>
            {items.map((i) => {
              const p = byId[i.productId];
              const old = priceChanges[i.productId];
              return (
                <div key={i.productId} className={`${styles.item} ${!i.available ? styles.itemUnavailable : ""}`}>
                  <span title={i.available ? "Chọn để thanh toán" : "Sản phẩm không đủ hàng – không thể thanh toán"}>
                    <Checkbox
                      label={<span className="sr-only">Chọn {i.name} để thanh toán</span>}
                      checked={i.available && selection.isSelected(i.productId)}
                      disabled={!i.available}
                      onChange={() => selection.toggle(i.productId)}
                    />
                  </span>
                  <ProductImage src={p?.imageUrl} productId={i.productId} alt={i.name} size={64} />
                  <div className={styles.info}>
                    <Link to={`/products/${i.productId}`} className={styles.name}>
                      {i.name}
                    </Link>
                    <p className="caption text-secondary">{p ? `${CATEGORY_META[p.category]?.short} · ${specSummary(p)}` : ""}</p>
                    <FlashSaleLine item={i} />
                    {old && !(i.flashSale && !i.flashSale.reason) && (
                      <Badge status="warning">
                        Giá vừa {i.price > old ? "tăng" : "giảm"}: {formatVnd(old)} → {formatVnd(i.price)}
                      </Badge>
                    )}
                    {!i.available && <Badge status="error">{i.availableQuantity > 0 ? `Chỉ còn ${i.availableQuantity} sản phẩm` : "Đã hết hàng"}</Badge>}
                  </div>
                  <QuantityStepper value={i.quantity} max={Math.max(i.availableQuantity, 1)} disabled={update.isPending} onChange={(q) => update.mutate({ productId: i.productId, quantity: q })} />
                  <strong className={styles.subtotal}>{formatVnd(i.subtotal)}</strong>
                  <button className={styles.remove} onClick={() => remove.mutate(i.productId)} aria-label={`Xóa ${i.name}`}>
                    <Icon name="trash" size={18} />
                  </button>
                </div>
              );
            })}
          </section>
        </div>

        <OrderSummary
          title={`Đã chọn ${checkout.count}/${count} sản phẩm`}
          itemCount={checkout.count}
          subtotal={checkout.total}
          showCoupon
          footer={
            <>
              <Button block size="lg" onClick={() => navigate("/checkout")} disabled={!checkout.items.length}>
                Thanh toán ({checkout.count} sản phẩm)
              </Button>
              {!checkout.items.length && <p className="caption text-secondary">Chọn ít nhất một sản phẩm để thanh toán.</p>}
              {unavailable.length > 0 && (
                <p className="caption text-secondary">Sản phẩm không đủ hàng không được thanh toán; các sản phẩm khác vẫn đặt bình thường.</p>
              )}
              <SecureNote>Giá, tồn kho và tương thích được kiểm tra lại khi thanh toán.</SecureNote>
              <Link to="/products" className={styles.continue}>
                ← Tiếp tục mua sắm
              </Link>
            </>
          }
        />
      </div>
    </div>
  );
}
