import { useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { Breadcrumb, Chip, EmptyState } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import ProductCard from "../../components/ProductCard/ProductCard";
import ProductRow from "../../components/ProductRow/ProductRow";
import CompareBar from "../../components/CompareBar/CompareBar";
import { useAllProducts, useCategories } from "../../hooks/useCatalog";
import { useCurrentBuildSelection } from "../../../builder/hooks/useBuilder";
import { incompatibilityReason } from "../../../builder/compatibility";
import { EXTRA_MENU, SORT_OPTIONS } from "../../../../utils/constants";
import { SPEC_FILTERS, buildOptions, matchesSpec } from "./filters";
import styles from "./ProductListPage.module.css";

const PAGE_SIZE = 12;

function FilterGroup({ title, children, defaultOpen = true }) {
  const [open, setOpen] = useState(defaultOpen);
  return (
    <div className={styles.group}>
      <button className={styles.groupHead} onClick={() => setOpen((o) => !o)} aria-expanded={open}>
        {title}
        <Icon name="chevronDown" size={16} style={{ transform: open ? "none" : "rotate(-90deg)", display: "block" }} />
      </button>
      {open && <div className={styles.groupBody}>{children}</div>}
    </div>
  );
}

/**
 * CUS-02 Danh sách / kết quả tìm kiếm / không có kết quả.
 * Query string: ?category=CPU (hoặc nhóm: KEYBOARD,MOUSE,HEADSET)&keyword=&brand=AMD,Intel&inStock=true&minPrice=&maxPrice=&sort=price,asc&spec.socket=AM5&compatible=1
 * Lọc keyword/category/giá ở backend; brand + spec + tương thích lọc client-side (catalog nhỏ).
 */
export default function ProductListPage() {
  const [params, setParams] = useSearchParams();
  const category = params.get("category") || "";
  const keyword = params.get("keyword") || "";
  const sort = params.get("sort") || "name,asc";
  const inStock = params.get("inStock") === "true";
  const compatibleOnly = params.get("compatible") === "1";
  const brands = params.get("brand")?.split(",").filter(Boolean) || [];
  const [view, setView] = useState("grid");
  const [visible, setVisible] = useState(PAGE_SIZE);
  const [priceDraft, setPriceDraft] = useState({ min: params.get("minPrice") || "", max: params.get("maxPrice") || "" });

  const { data: categories = [] } = useCategories();
  const query = useAllProducts({
    category: category || undefined,
    keyword: keyword || undefined,
    minPrice: params.get("minPrice") || undefined,
    maxPrice: params.get("maxPrice") || undefined,
    sort,
  });
  const { selected, hasSelection, build } = useCurrentBuildSelection();

  // Nhóm nhiều category (VD Gear) không có bộ lọc spec chung; chọn một loại con để lọc theo spec.
  const groupCodes = category.includes(",") ? category.split(",").filter(Boolean) : [];
  const groupMenu = groupCodes.length ? EXTRA_MENU.find((m) => m.to === `/products?category=${category}`) : null;
  const specFilters = groupCodes.length ? [] : SPEC_FILTERS[category] || [];
  const specValues = Object.fromEntries(specFilters.map((f) => [f.key, params.get(`spec.${f.key}`)?.split(",").filter(Boolean) || []]));

  const base = useMemo(() => query.data || [], [query.data]);
  const filtered = useMemo(
    () =>
      base.filter(
        (p) =>
          (!inStock || p.availableQuantity > 0) &&
          (!brands.length || brands.includes(p.brand)) &&
          specFilters.every((f) => matchesSpec(p, f, specValues[f.key])) &&
          (!compatibleOnly || !incompatibilityReason(p, selected))
      ),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [base, inStock, brands.join(), JSON.stringify(specValues), compatibleOnly, selected]
  );
  const compatibleCount = useMemo(() => base.filter((p) => !incompatibilityReason(p, selected)).length, [base, selected]);
  const brandOptions = useMemo(() => {
    const c = {};
    base.forEach((p) => (c[p.brand] = (c[p.brand] || 0) + 1));
    return Object.entries(c).sort();
  }, [base]);

  const update = (patch) => {
    const next = new URLSearchParams(params);
    Object.entries(patch).forEach(([k, v]) => (v === undefined || v === null || v === "" || (Array.isArray(v) && !v.length) ? next.delete(k) : next.set(k, Array.isArray(v) ? v.join(",") : v)));
    setParams(next);
    setVisible(PAGE_SIZE);
  };
  const toggleIn = (list, value) => (list.includes(value) ? list.filter((x) => x !== value) : [...list, value]);

  const nameOf = (code) => categories.find((c) => c.code === code)?.name || code;
  const categoryName = !category
    ? "Tất cả sản phẩm"
    : groupCodes.length
      ? groupMenu?.label || groupCodes.map(nameOf).join(", ")
      : nameOf(category);
  const title = keyword ? `Kết quả cho “${keyword}”` : categoryName;

  const activeChips = [
    compatibleOnly && { label: "Tương thích build", clear: { compatible: null } },
    inStock && { label: "Còn hàng", clear: { inStock: null } },
    ...brands.map((b) => ({ label: b, clear: { brand: brands.filter((x) => x !== b) } })),
    ...specFilters.flatMap((f) =>
      specValues[f.key].map((v) => ({
        label: f.buckets?.find((b) => b.value === v)?.label || v,
        clear: { [`spec.${f.key}`]: specValues[f.key].filter((x) => x !== v) },
      }))
    ),
    (params.get("minPrice") || params.get("maxPrice")) && { label: "Khoảng giá", clear: { minPrice: null, maxPrice: null } },
  ].filter(Boolean);

  const clearAll = () => {
    const next = new URLSearchParams();
    if (category) next.set("category", category);
    if (keyword) next.set("keyword", keyword);
    setParams(next);
    setPriceDraft({ min: "", max: "" });
  };

  return (
    <div className={styles.page}>
      <Breadcrumb
        items={[{ label: "Trang chủ", to: "/" }, { label: keyword ? "Tìm kiếm" : "Linh kiện", to: "/products" }, ...(category ? [{ label: categoryName }] : [])]}
      />
      <div className={styles.titleRow}>
        <h1 className="h1">{title}</h1>
        <span className="body-sm text-secondary">{filtered.length} sản phẩm</span>
      </div>

      <div className={styles.layout}>
        {/* Sidebar filters */}
        <aside className={styles.sidebar}>
          <div className={styles.sideHead}>
            <h2 className="h3">Bộ lọc</h2>
            <button className={styles.link} onClick={clearAll}>
              Xóa tất cả
            </button>
          </div>

          {hasSelection && (
            <div className={styles.compatBox}>
              <Checkbox label="Tương thích với build của tôi" count={compatibleCount} checked={compatibleOnly} onChange={() => update({ compatible: compatibleOnly ? null : "1" })} />
              <p className="caption text-secondary">
                Đang so với: “{build?.name}” ({build?.items.length}/8 linh kiện)
              </p>
            </div>
          )}

          {groupCodes.length > 0 && (
            <FilterGroup title="Loại">
              {groupCodes.map((code) => (
                <Checkbox
                  key={code}
                  type="radio"
                  name="category"
                  label={nameOf(code)}
                  count={base.filter((p) => p.category === code).length}
                  checked={false}
                  onChange={() => update({ category: code })}
                />
              ))}
            </FilterGroup>
          )}

          {!category && (
            <FilterGroup title="Danh mục">
              {categories.map((c) => (
                <Checkbox key={c.code} type="radio" name="category" label={c.name} checked={category === c.code} onChange={() => update({ category: c.code })} />
              ))}
            </FilterGroup>
          )}

          <FilterGroup title="Tình trạng">
            <Checkbox label="Chỉ hàng còn" count={base.filter((p) => p.availableQuantity > 0).length} checked={inStock} onChange={() => update({ inStock: inStock ? null : "true" })} />
          </FilterGroup>

          <FilterGroup title="Hãng">
            {brandOptions.map(([b, n]) => (
              <Checkbox key={b} label={b} count={n} checked={brands.includes(b)} onChange={() => update({ brand: toggleIn(brands, b) })} />
            ))}
          </FilterGroup>

          {specFilters.map((f) => {
            const opts = buildOptions(f, base);
            if (!opts.length) return null;
            return (
              <FilterGroup key={f.key} title={f.label}>
                {opts.map((o) => (
                  <Checkbox
                    key={o.value}
                    label={o.label}
                    count={o.count}
                    checked={specValues[f.key].includes(String(o.value))}
                    onChange={() => update({ [`spec.${f.key}`]: toggleIn(specValues[f.key], String(o.value)) })}
                  />
                ))}
              </FilterGroup>
            );
          })}

          <FilterGroup title="Khoảng giá">
            <form
              className={styles.priceForm}
              onSubmit={(e) => {
                e.preventDefault();
                update({ minPrice: priceDraft.min, maxPrice: priceDraft.max });
              }}
            >
              <input inputMode="numeric" placeholder="Từ" value={priceDraft.min} onChange={(e) => setPriceDraft((d) => ({ ...d, min: e.target.value.replace(/\D/g, "") }))} />
              <input inputMode="numeric" placeholder="Đến" value={priceDraft.max} onChange={(e) => setPriceDraft((d) => ({ ...d, max: e.target.value.replace(/\D/g, "") }))} />
              <Button type="submit" variant="secondary" size="sm" block>
                Áp dụng
              </Button>
            </form>
          </FilterGroup>
        </aside>

        {/* Results */}
        <section className={styles.results}>
          <div className={styles.toolbar}>
            <div className={styles.chips}>
              {activeChips.length > 0 && <span className="body-sm text-secondary">Đang lọc:</span>}
              {activeChips.map((c) => (
                <Chip key={c.label} onRemove={() => update(c.clear)}>
                  {c.label}
                </Chip>
              ))}
              {activeChips.length > 0 && (
                <button className={styles.link} onClick={clearAll}>
                  Xóa tất cả
                </button>
              )}
            </div>
            <select className={styles.sort} value={sort} onChange={(e) => update({ sort: e.target.value })} aria-label="Sắp xếp">
              {SORT_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  Sắp xếp: {o.label}
                </option>
              ))}
            </select>
            <div className={styles.viewToggle}>
              <button className={view === "grid" ? styles.viewActive : ""} onClick={() => setView("grid")} aria-label="Dạng lưới">
                <Icon name="grid" size={18} />
              </button>
              <button className={view === "list" ? styles.viewActive : ""} onClick={() => setView("list")} aria-label="Dạng danh sách">
                <Icon name="list" size={18} />
              </button>
            </div>
          </div>

          {query.isLoading ? (
            <PageLoader />
          ) : filtered.length === 0 ? (
            <div className={styles.empty}>
              <EmptyState
                icon="search"
                title={keyword ? `Không tìm thấy sản phẩm cho “${keyword}”` : "Không có sản phẩm phù hợp bộ lọc"}
                description="Thử bỏ bớt bộ lọc, kiểm tra chính tả hoặc dùng từ khoá chung hơn (VD: “RTX 4060”, “DDR5”)."
                action={
                  <>
                    <Button variant="secondary" onClick={clearAll}>
                      Xóa bộ lọc
                    </Button>
                    <Button to="/builder/ai" icon="sparkle">
                      Hỏi AI gợi ý
                    </Button>
                  </>
                }
              />
            </div>
          ) : (
            <>
              {view === "grid" ? (
                <div className={styles.grid}>
                  {filtered.slice(0, visible).map((p) => (
                    <ProductCard key={p.id} product={p} />
                  ))}
                </div>
              ) : (
                <div className={styles.list}>
                  {filtered.slice(0, visible).map((p) => (
                    <ProductRow key={p.id} product={p} />
                  ))}
                </div>
              )}
              <div className={styles.more}>
                <span className="body-sm text-secondary">
                  Đang xem {Math.min(visible, filtered.length)} / {filtered.length} sản phẩm
                </span>
                {visible < filtered.length && (
                  <Button variant="secondary" onClick={() => setVisible((v) => v + PAGE_SIZE)}>
                    Xem thêm {Math.min(PAGE_SIZE, filtered.length - visible)} sản phẩm
                  </Button>
                )}
              </div>
            </>
          )}
        </section>
      </div>
      <CompareBar />
    </div>
  );
}
