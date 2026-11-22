import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { Breadcrumb, EmptyState, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useAllProducts } from "../../hooks/useCatalog";
import { useAddToCart } from "../../../cart/hooks/useCart";
import { useAddToBuild } from "../../../builder/hooks/useBuilder";
import { compareStore, useCompare, MAX_COMPARE } from "../../compareStore";
import { CATEGORY_META, isBuildCategory } from "../../../../utils/constants";
import { formatSpecValue, formatVnd, SPEC_LABELS } from "../../../../utils/format";
import styles from "./ComparePage.module.css";

/** CUS-04 So sánh sản phẩm (tối đa 4, cùng danh mục; tô vàng dòng khác nhau). */
export default function ComparePage() {
  const items = useCompare();
  const { data: all = [], isLoading } = useAllProducts();
  const [diffOnly, setDiffOnly] = useState(true);
  const cart = useAddToCart();
  const build = useAddToBuild();

  const products = useMemo(() => items.map((i) => all.find((p) => p.id === i.id)).filter(Boolean), [items, all]);
  const category = products[0]?.category;
  const label = CATEGORY_META[category]?.short || "";

  const rows = useMemo(() => {
    const keys = [...new Set(products.flatMap((p) => Object.keys(p.specifications || {})))];
    return [
      { key: "brand", label: "Hãng", values: products.map((p) => p.brand) },
      ...keys.map((k) => ({
        key: k,
        label: SPEC_LABELS[k] || k,
        values: products.map((p) => (p.specifications?.[k] === undefined ? "—" : formatSpecValue(p.specifications[k]))),
      })),
    ].map((r) => ({ ...r, differs: new Set(r.values).size > 1 }));
  }, [products]);

  if (isLoading) return <PageLoader />;

  if (!products.length)
    return (
      <div className={styles.page}>
        <EmptyState
          icon="grid"
          title="Chưa có sản phẩm để so sánh"
          description="Chọn “So sánh” ở danh sách sản phẩm hoặc trang chi tiết (tối đa 4 sản phẩm cùng danh mục)."
          action={<Button to="/products">Xem sản phẩm</Button>}
        />
      </div>
    );

  const visibleRows = diffOnly ? rows.filter((r) => r.differs) : rows;
  const cols = { "--cols": MAX_COMPARE };

  return (
    <div className={styles.page}>
      <Breadcrumb items={[{ label: "Trang chủ", to: "/" }, { label, to: `/products?category=${category}` }, { label: "So sánh" }]} />
      <div className={styles.head}>
        <h1 className="h1">
          So sánh {label} ({products.length}/{MAX_COMPARE})
        </h1>
        <Checkbox label="Chỉ hiển thị khác biệt" checked={diffOnly} onChange={() => setDiffOnly((d) => !d)} />
      </div>
      <p className="body-sm text-secondary">Chỉ so sánh sản phẩm cùng danh mục, tối đa 4. Dòng tô vàng = thông số khác nhau.</p>

      <div className={styles.table}>
        <div className={styles.row} style={cols}>
          <div className={styles.labelCell}>Sản phẩm</div>
          {Array.from({ length: MAX_COMPARE }, (_, i) => {
            const p = products[i];
            if (!p)
              return (
                <Link key={`add-${i}`} to={`/products?category=${category}`} className={styles.addCell}>
                  <Icon name="plus" size={24} />
                  Thêm {label}
                </Link>
              );
            const out = p.availableQuantity <= 0;
            return (
              <div key={p.id} className={styles.productCell}>
                <button className={styles.remove} onClick={() => compareStore.remove(p.id)} aria-label="Bỏ khỏi so sánh">
                  <Icon name="x" size={16} />
                </button>
                <ProductImage src={p.imageUrl} size={84} />
                <Link to={`/products/${p.id}`} className={styles.name}>
                  {p.name}
                </Link>
                <strong>{formatVnd(p.price)}</strong>
                {out ? (
                  <Badge status="error">Hết hàng</Badge>
                ) : p.availableQuantity <= 3 ? (
                  <Badge status="warning">Còn {p.availableQuantity}</Badge>
                ) : (
                  <Badge status="success">Còn hàng</Badge>
                )}
                <div className={styles.actions}>
                  {isBuildCategory(p.category) && (
                    <Button variant="secondary" size="sm" icon="plus" block onClick={() => build.add(p)}>
                      Build
                    </Button>
                  )}
                  <Button size="sm" icon="cart" onClick={() => cart.add(p.id)} disabled={out} aria-label="Thêm vào giỏ" />
                </div>
              </div>
            );
          })}
        </div>
        {visibleRows.map((r) => (
          <div key={r.key} className={`${styles.row} ${r.differs ? styles.diff : ""}`} style={cols}>
            <div className={styles.labelCell}>{r.label}</div>
            {Array.from({ length: MAX_COMPARE }, (_, i) => (
              <div key={i} className={styles.cell}>
                {r.values[i] ?? ""}
              </div>
            ))}
          </div>
        ))}
      </div>
      {diffOnly && <p className="caption text-tertiary">Tắt “Chỉ hiển thị khác biệt” để xem thêm các dòng giống nhau.</p>}
    </div>
  );
}
