import Price from "../../../flashsale/components/Price";
import { displayPrice } from "../../../flashsale/pricing";
import { useMemo, useState } from "react";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import { Drawer } from "../../../../components/ui/Modal/Modal";
import { Chip, EmptyState, ProductImage } from "../../../../components/ui/misc/misc";
import { specSummary } from "../../../../utils/format";
import { incompatibilityReason } from "../../compatibility";
import styles from "./ComponentSelector.module.css";

/**
 * BLD-01 Component Selector (drawer).
 * Mặc định chỉ hiện linh kiện tương thích; tắt đi thì hiện tất cả (mờ) kèm lý do.
 */
export default function ComponentSelector({ open, category, meta, products, selected, budgetLeft, onClose, onChoose }) {
  const [keyword, setKeyword] = useState("");
  const [compatibleOnly, setCompatibleOnly] = useState(true);
  const [brand, setBrand] = useState(null);
  const [sort, setSort] = useState("price,asc");

  const others = useMemo(() => {
    const o = { ...selected };
    delete o[category];
    return o;
  }, [selected, category]);

  const list = useMemo(() => {
    const k = keyword.toLowerCase();
    return products
      .filter((p) => p.category === category && p.active !== false)
      .filter((p) => !k || `${p.name} ${p.brand} ${specSummary(p)}`.toLowerCase().includes(k))
      .filter((p) => !brand || p.brand === brand)
      .map((p) => {
        const reason = incompatibilityReason(p, others);
        const overBudget = budgetLeft != null && displayPrice(p).price > budgetLeft + (displayPrice(selected[category]).price || 0);
        const outOfStock = p.availableQuantity <= 0;
        return { p, reason, overBudget, outOfStock, ok: !reason && !outOfStock };
      })
      .sort((a, b) => (sort === "price,asc" ? displayPrice(a.p).price - displayPrice(b.p).price : displayPrice(b.p).price - displayPrice(a.p).price));
  }, [products, category, keyword, brand, others, budgetLeft, selected, sort]);

  const brands = [...new Set(products.filter((p) => p.category === category).map((p) => p.brand))];
  const compatibleCount = list.filter((x) => x.ok).length;
  const shown = compatibleOnly ? list.filter((x) => x.ok) : list;
  const context = [others.CPU && `${others.CPU.specifications?.socket}`, others.MAINBOARD && `${others.MAINBOARD.specifications?.ramType}`, others.PSU && `nguồn ${others.PSU.specifications?.wattage}W`]
    .filter(Boolean)
    .join(" · ");

  return (
    <Drawer open={open} onClose={onClose} title={`Chọn ${meta?.short || ""}`} subtitle={context ? `Đang lọc theo build: ${context}` : "Chưa có linh kiện nào để lọc tương thích"}>
      <div className={styles.search}>
        <Icon name="search" size={18} />
        <input autoFocus value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Tìm theo tên, chip, thông số..." />
      </div>
      <div className={styles.filters}>
        <Checkbox label="Chỉ hiện tương thích" count={compatibleCount} checked={compatibleOnly} onChange={() => setCompatibleOnly((v) => !v)} />
        {brands.map((b) => (
          <Chip key={b} active={brand === b} onClick={() => setBrand(brand === b ? null : b)} onRemove={brand === b ? () => setBrand(null) : undefined}>
            {b}
          </Chip>
        ))}
        <select className={styles.sort} value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sắp xếp">
          <option value="price,asc">Giá tăng dần</option>
          <option value="price,desc">Giá giảm dần</option>
        </select>
      </div>

      {shown.length === 0 ? (
        <EmptyState
          icon="search"
          title="Không có linh kiện phù hợp"
          description={compatibleOnly ? "Tắt “Chỉ hiện tương thích” để xem tất cả, hoặc đổi linh kiện khác trong build." : "Thử từ khoá khác."}
        />
      ) : (
        <div className={styles.list}>
          {shown.map(({ p, reason, overBudget, outOfStock, ok }) => {
            const current = selected[category]?.id === p.id;
            return (
              <div key={p.id} className={`${styles.item} ${!ok ? styles.dim : ""}`}>
                <ProductImage src={p.imageUrl} size={56} />
                <div className={styles.info}>
                  <p className={styles.name}>{p.name}</p>
                  <p className={styles.specs}>{specSummary(p)}</p>
                  {outOfStock ? (
                    <Badge status="error">Hết hàng</Badge>
                  ) : reason ? (
                    <Badge status="error">{reason}</Badge>
                  ) : overBudget ? (
                    <Badge status="warning">Vượt ngân sách còn lại</Badge>
                  ) : (
                    <Badge status="success">Tương thích</Badge>
                  )}
                </div>
                <div className={styles.side}>
                  <Price product={p} />
                  {current ? (
                    <Badge status="neutral" icon={false}>
                      Đang chọn
                    </Badge>
                  ) : (
                    <Button variant={ok ? "primary" : "secondary"} onClick={() => onChoose(p)} disabled={outOfStock}>
                      Chọn
                    </Button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
      <p className="caption text-tertiary" style={{ marginTop: 12 }}>
        Linh kiện không tương thích vẫn hiển thị (mờ) khi tắt “Chỉ hiện tương thích”, kèm lý do.
      </p>
    </Drawer>
  );
}
