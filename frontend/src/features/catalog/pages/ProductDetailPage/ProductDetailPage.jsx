import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useAuth } from "../../../auth/AuthContext";
import { useProductTracking } from "../../../crm/useProductTracking";
import { trackingStore } from "../../../crm/trackingStore";
import EngagePopup from "../../../crm/components/EngagePopup";
import WatchButton from "../../../crm/components/WatchButton";
import { useCanWatch, useMarketingPreference, useToggleWatch, useWatchStatus } from "../../../crm/hooks/useWatch";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { Breadcrumb, EmptyState, ProductImage, QuantityStepper, SectionHeader, Tabs } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { ProductGrid } from "../../components/ProductCard/ProductCard";
import { useAllProducts, useProduct } from "../../hooks/useCatalog";
import { useAddToCart } from "../../../cart/hooks/useCart";
import { useAddToBuild, useCurrentBuildSelection } from "../../../builder/hooks/useBuilder";
import { incompatibilityReason } from "../../../builder/compatibility";
import { compareStore, useCompare, MAX_COMPARE } from "../../compareStore";
import { CATEGORY_META, isBuildCategory } from "../../../../utils/constants";
import { formatSpecValue, formatVnd, SPEC_LABELS, specSummary } from "../../../../utils/format";
import { displayPrice } from "../../../flashsale/pricing";
import { SaleBox } from "../../../flashsale/components/FlashSale";
import styles from "./ProductDetailPage.module.css";

/** Danh mục thường build cùng, theo category của sản phẩm đang xem. */
const RELATED = {
  CPU: ["MAINBOARD", "RAM", "COOLER", "PSU"],
  MAINBOARD: ["CPU", "RAM", "STORAGE", "CASE"],
  RAM: ["MAINBOARD", "CPU", "STORAGE", "GPU"],
  GPU: ["PSU", "CASE", "CPU", "MAINBOARD"],
  STORAGE: ["MAINBOARD", "RAM", "CASE", "PSU"],
  PSU: ["GPU", "CASE", "MAINBOARD", "CPU"],
  CASE: ["PSU", "COOLER", "MAINBOARD", "GPU"],
  COOLER: ["CPU", "CASE", "MAINBOARD", "RAM"],
};

/** Kiểm tra tương thích sản phẩm đang xem với build hiện tại -> danh sách dòng ✓ / ⚠. */
function compatibilityLines(product, selected) {
  const lines = [];
  const reason = incompatibilityReason(product, selected);
  const others = Object.entries(selected).filter(([cat]) => cat !== product.category);
  if (reason) lines.push({ ok: false, text: reason });
  else if (others.length) lines.push({ ok: true, text: `Tương thích với ${others.map(([, p]) => p.name).slice(0, 2).join(", ")}${others.length > 2 ? "…" : ""}` });
  if (selected[product.category]) lines.push({ ok: null, text: `Sẽ thay thế ${selected[product.category].name} trong build` });
  return lines;
}

/** CUS-03 Chi tiết sản phẩm (Default + Out of stock). */
export default function ProductDetailPage() {
  const { id } = useParams();
  const { data: product, isLoading, error } = useProduct(id);
  const { data: all = [] } = useAllProducts();
  const { selected, build, hasSelection } = useCurrentBuildSelection();
  const cart = useAddToCart();
  const addBuild = useAddToBuild();
  const compare = useCompare();
  const toast = useToast();
  const [qty, setQty] = useState(1);
  const [tab, setTab] = useState("specs");
  const [activeImg, setActiveImg] = useState(0);
  const specsRef = useRef(null);
  const descRef = useRef(null);
  const relatedRef = useRef(null);

  // CRM: VIEWED khi mở trang, ENGAGED sau 45s xem thực → popup (tối đa 1 lần mỗi phiên):
  //   chưa đăng nhập → mời đăng nhập; khách đã đăng nhập, chưa theo dõi → mời theo dõi + opt-in email.
  const { isAuthenticated } = useAuth();
  const canWatch = useCanWatch();
  const { engaged } = useProductTracking(product?.id);
  const { data: watchStatus } = useWatchStatus(product?.id);
  const { data: marketing } = useMarketingPreference();
  const toggleWatch = useToggleWatch();
  const [engagePopup, setEngagePopup] = useState(null);   // null | "login" | "watch"
  useEffect(() => {
    if (!engaged || trackingStore.wasPopupShown()) return;
    let mode = null;
    if (!isAuthenticated) mode = "login";
    else if (canWatch && watchStatus && !watchStatus.watching) mode = "watch";
    if (!mode) return;
    trackingStore.markPopupShown();
    setEngagePopup(mode);
  }, [engaged, isAuthenticated, canWatch, watchStatus]);

  const related = useMemo(() => {
    if (!product) return [];
    return (RELATED[product.category] || [])
      .map((cat) => all.find((p) => p.category === cat && p.active && !incompatibilityReason(p, { [product.category]: product })))
      .filter(Boolean);
  }, [all, product]);

  const alternatives = useMemo(
    () => (product ? all.filter((p) => p.category === product.category && p.id !== product.id && p.availableQuantity > 0).slice(0, 4) : []),
    [all, product]
  );

  if (isLoading) return <PageLoader />;
  if (error || !product)
    return (
      <EmptyState icon="search" title="Không tìm thấy sản phẩm" description="Sản phẩm có thể đã ngừng kinh doanh." action={<Button to="/products">Xem sản phẩm khác</Button>} />
    );

  const outOfStock = product.availableQuantity <= 0 || !product.active;
  const shown = displayPrice(product);
  const specs = Object.entries(product.specifications || {});
  const half = Math.ceil(specs.length / 2);
  const inCompare = compare.some((c) => c.id === product.id);
  const lines = compatibilityLines(product, selected);

  const scrollTo = (value) => {
    setTab(value);
    ({ specs: specsRef, desc: descRef, related: relatedRef })[value].current?.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  return (
    <div className={styles.page}>
      <Breadcrumb
        items={[
          { label: "Trang chủ", to: "/" },
          { label: "Linh kiện", to: "/products" },
          { label: CATEGORY_META[product.category]?.short || product.category, to: `/products?category=${product.category}` },
          { label: product.name },
        ]}
      />

      <section className={styles.top}>
        <div className={styles.gallery}>
          <ProductImage src={product.imageUrl} alt={product.name} height={400} iconSize={48} className={styles.mainImage} />
          <div className={styles.thumbs}>
            {[0, 1, 2, 3, 4].map((i) => (
              <button key={i} className={`${styles.thumb} ${i === activeImg ? styles.thumbActive : ""}`} onClick={() => setActiveImg(i)} aria-label={`Ảnh ${i + 1}`}>
                <ProductImage src={i === 0 ? product.imageUrl : null} height={72} iconSize={24} />
              </button>
            ))}
          </div>
        </div>

        <div className={styles.info}>
          <p className="caption text-tertiary">
            {product.brand} · SKU: {product.sku}
          </p>
          <h1 className={styles.title}>{product.name}</h1>
          <div className={styles.priceRow}>
            <span className={`${styles.price} ${shown.sale ? styles.salePrice : ""}`}>{formatVnd(shown.price)}</span>
            {shown.sale && (
              <>
                <span className={styles.oldPrice}>{formatVnd(shown.originalPrice)}</span>
                <span className={styles.saleDiscount}>-{shown.sale.discountPercent}%</span>
              </>
            )}
            {outOfStock ? <Badge status="error">Tạm hết hàng</Badge> : <Badge status="success">Còn {product.availableQuantity} sản phẩm</Badge>}
          </div>
          {product.flashSale && <SaleBox flashSale={product.flashSale} />}
          <ul className={styles.highlights}>
            {specs.slice(0, 3).map(([k, v]) => (
              <li key={k}>
                {SPEC_LABELS[k] || k}: {formatSpecValue(v)}
              </li>
            ))}
          </ul>

          {/* Tương thích với build hiện tại (chỉ với linh kiện lắp vào PC Builder) */}
          {isBuildCategory(product.category) && <div className={styles.compat}>
            <div className={styles.compatHead}>
              <strong>Tương thích với build hiện tại</strong>
              {build && (
                <Link to="/builder" className={styles.compatLink}>
                  {build.name} <Icon name="chevronRight" size={14} />
                </Link>
              )}
            </div>
            {hasSelection ? (
              lines.map((l, i) => (
                <p key={i} className={`${styles.compatLine} ${l.ok === false ? styles.warn : l.ok ? styles.ok : ""}`}>
                  <Icon name={l.ok === false ? "alert" : l.ok ? "check" : "info"} size={16} />
                  {l.text}
                </p>
              ))
            ) : (
              <p className="caption text-tertiary">Chưa có build? → bấm “Thêm vào build” để bắt đầu build với sản phẩm này.</p>
            )}
          </div>}

          {outOfStock ? (
            <div className={styles.oos}>
              <p className="body-sm">Sản phẩm tạm hết hàng. Bạn có thể xem các sản phẩm tương đương bên dưới.</p>
              <div className={styles.actions}>
                <WatchButton productId={product.id} outOfStock />
                {isBuildCategory(product.category) && (
                  <Button variant="outline" icon="plus" onClick={() => addBuild.add(product)}>
                    Vẫn thêm vào build
                  </Button>
                )}
              </div>
            </div>
          ) : (
            <div className={styles.actions}>
              <QuantityStepper value={qty} max={product.availableQuantity} onChange={setQty} />
              {isBuildCategory(product.category) && (
                <Button variant="secondary" icon="plus" onClick={() => addBuild.add(product)} loading={addBuild.isPending}>
                  Thêm vào build
                </Button>
              )}
              <Button className={styles.grow} onClick={() => cart.add(product.id, qty)} loading={cart.isPending}>
                Thêm vào giỏ
              </Button>
            </div>
          )}
          {!outOfStock && (
            <div className={styles.actions}>
              <WatchButton productId={product.id} />
              <span className="caption text-tertiary">Nhận email khi giảm giá hoặc có cập nhật</span>
            </div>
          )}

          <div className={styles.perks}>
            <span>
              <Icon name="truck" size={16} /> Giao 2–4 ngày
            </span>
            <span>
              <Icon name="shield" size={16} /> Bảo hành 36 tháng
            </span>
            <span>
              <Icon name="refresh" size={16} /> Đổi trả 7 ngày
            </span>
          </div>
          <Checkbox
            label="Thêm vào so sánh"
            checked={inCompare}
            onChange={() => {
              const r = compareStore.toggle(product);
              if (r === "full") toast.warning(`Chỉ so sánh tối đa ${MAX_COMPARE} sản phẩm`);
              if (r === "category-mismatch") toast.warning("Chỉ so sánh các sản phẩm cùng danh mục");
              if (r === "added") toast.success("Đã thêm vào so sánh", { action: { label: "So sánh", to: `/compare` } });
            }}
          />
        </div>
      </section>

      {outOfStock && alternatives.length > 0 && (
        <section className={styles.block}>
          <SectionHeader title="Sản phẩm tương đương còn hàng" />
          <ProductGrid products={alternatives} columns={4} />
        </section>
      )}

      <div className={styles.tabsBar}>
        <Tabs
          value={tab}
          onChange={scrollTo}
          items={[
            { value: "specs", label: "Thông số kỹ thuật" },
            { value: "desc", label: "Mô tả" },
            { value: "related", label: "Sản phẩm liên quan" },
          ]}
        />
      </div>

      <section ref={specsRef} className={styles.block}>
        <h2 className="h2">Thông số kỹ thuật</h2>
        <div className={styles.specGrid}>
          {[specs.slice(0, half), specs.slice(half)].map((col, i) => (
            <table key={i} className={styles.specTable}>
              <tbody>
                {col.map(([k, v]) => (
                  <tr key={k}>
                    <th>{SPEC_LABELS[k] || k}</th>
                    <td>{formatSpecValue(v)}</td>
                  </tr>
                ))}
                {i === 1 && (
                  <tr>
                    <th>Hãng</th>
                    <td>{product.brand}</td>
                  </tr>
                )}
              </tbody>
            </table>
          ))}
        </div>
      </section>

      <section ref={descRef} className={`${styles.block} ${styles.desc}`}>
        <div>
          <h2 className="h2">Mô tả</h2>
          <p className="body text-secondary">{product.description || "Đang cập nhật mô tả sản phẩm."}</p>
          <p className="body-sm text-tertiary">Tóm tắt thông số: {specSummary(product)}</p>
        </div>
        <ProductImage height={220} />
      </section>

      <section ref={relatedRef} className={styles.block}>
        <SectionHeader title="Thường được build cùng" action="Xem tất cả" actionTo="/products" />
        <ProductGrid products={related} columns={4} />
      </section>

      <EngagePopup
        open={!!engagePopup}
        mode={engagePopup}
        onClose={() => setEngagePopup(null)}
        productName={product.name}
        redirectTo={`/products/${product.id}`}
        showOptIn={!marketing?.marketingOptIn}
        watching={toggleWatch.isPending}
        onWatch={(optIn) =>
          toggleWatch.mutate({ productId: product.id, watch: true, optIn }, { onSettled: () => setEngagePopup(null) })
        }
      />
    </div>
  );
}
