import { useState } from "react";
import Button from "../../../components/ui/Button/Button";
import Modal from "../../../components/ui/Modal/Modal";
import { useAllAdminProducts } from "../../admin/hooks/useAdmin";
import { useCategories } from "../../catalog/hooks/useCatalog";
import { formatVnd } from "../../../utils/format";
import { fromPercent, lineError } from "./saleForm";
import common from "../../admin/components/admin.module.css";
import styles from "./adminSale.module.css";

function ProductPicker({ items, onAdd, onClose }) {
  const { data, isLoading, error } = useAllAdminProducts({});
  const { data: categories = [] } = useCategories();
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const [chosen, setChosen] = useState([]);
  const products = (data?.items || []).filter(p => p.active && !items.some(i => i.productId === p.id));
  const matches = products.filter(p => (!category || p.category === category) &&
    (p.name + " " + p.sku).toLowerCase().includes(query.trim().toLowerCase()));
  return <Modal open onClose={onClose} title="Chọn sản phẩm" width={680} footer={
    <Button disabled={!chosen.length} onClick={() => {
      onAdd(products.filter(p => chosen.includes(p.id)).map(p => ({
        productId: p.id, name: p.name, sku: p.sku, originalPrice: p.price, stock: p.availableQuantity, active: p.active,
        salePrice: fromPercent(p.price, 10), quota: 1, perCustomerLimit: 1,
      })));
      onClose();
    }}>Thêm {chosen.length} sản phẩm</Button>}>
    <div className={styles.tools}>
      <input className={styles.input} autoFocus aria-label="Tìm theo tên hoặc SKU" placeholder="Tìm theo tên hoặc SKU"
        value={query} onChange={e => setQuery(e.target.value)} />
      <select className={common.select} aria-label="Danh mục" value={category} onChange={e => setCategory(e.target.value)}>
        <option value="">Tất cả danh mục</option>
        {categories.map(c => <option key={c.code} value={c.code}>{c.name}</option>)}
      </select>
    </div>
    {isLoading && <p>Đang tải sản phẩm…</p>}
    {error && <p role="alert">{error.message}</p>}
    {!isLoading && !error && !matches.length && <p>Không có sản phẩm phù hợp.</p>}
    {matches.map(p => <label key={p.id} className={styles.choice}>
      <input type="checkbox" checked={chosen.includes(p.id)} onChange={e => setChosen(e.target.checked
        ? [...chosen, p.id] : chosen.filter(id => id !== p.id))} />
      <span><strong>{p.name}</strong><small>{p.sku}</small></span><span>{formatVnd(p.price)}</span>
    </label>)}
  </Modal>;
}

function NumberBox({ label, value, change, step = 1 }) {
  return <input className={styles.number} type="number" aria-label={label} step={step}
    value={value} onChange={e => change(e.target.value)} />;
}

export default function SaleItemsEditor({ items, setItems }) {
  const [picker, setPicker] = useState(false);
  const [selected, setSelected] = useState([]);
  const [bulk, setBulk] = useState({ percent: "", quota: "", perCustomerLimit: "" });
  const update = (id, field, value) => setItems(items.map(row => row.productId === id ? { ...row, [field]: value } : row));
  const selectedCount = items.filter(row => selected.includes(row.productId)).length;
  const apply = () => setItems(items.map(row => selected.includes(row.productId) ? {
    ...row, salePrice: bulk.percent === "" ? row.salePrice : fromPercent(row.originalPrice, bulk.percent),
    quota: bulk.quota || row.quota, perCustomerLimit: bulk.perCustomerLimit || row.perCustomerLimit,
  } : row));
  return <section className={styles.card}>
    <div className={styles.heading}><h2>Sản phẩm ({items.length})</h2><Button variant="secondary" icon="plus" onClick={() => setPicker(true)}>Chọn sản phẩm</Button></div>
    {picker && <ProductPicker items={items} onClose={() => setPicker(false)} onAdd={rows => setItems([...items, ...rows])} />}
    {!!selectedCount && <div className={styles.tools}>
      {Object.entries({ percent: "Giảm (%)", quota: "Số suất", perCustomerLimit: "Giới hạn/khách" }).map(([key, title]) =>
        <label className={styles.field} key={key}>{title}<NumberBox label={title + " áp nhanh"} value={bulk[key]}
          change={v => setBulk({ ...bulk, [key]: v })} /></label>)}
      <Button variant="secondary" onClick={apply}>Áp nhanh cho {selectedCount} dòng</Button>
    </div>}
    {!!items.length && <div className={common.tableWrap}><table className={common.table}>
      <thead><tr><th><input type="checkbox" aria-label="Chọn tất cả dòng" checked={selectedCount === items.length}
        onChange={e => setSelected(e.target.checked ? items.map(r => r.productId) : [])} /></th>
        {["Sản phẩm", "Giá gốc", "Giá sale (đ)", "Giảm (%)", "Số suất", "Giới hạn/khách", ""].map(t => <th key={t}>{t}</th>)}</tr></thead>
      <tbody>{items.map(row => {
        const id = row.productId;
        const error = lineError(row);
        const box = (label, field) => <NumberBox label={label + " " + row.sku} value={row[field]}
          change={v => update(id, field, v)} />;
        return <tr key={id}><td><input type="checkbox" aria-label={"Chọn " + row.sku} checked={selected.includes(id)}
          onChange={e => setSelected(e.target.checked ? [...selected, id] : selected.filter(key => key !== id))} /></td>
          <td><strong>{row.name}</strong><small>{row.sku} · Tồn {row.stock}</small>
            {error && <small className={styles.error}>{error}</small>}
            {+row.quota > row.stock && <small className={styles.warn}>Số suất vượt tồn kho.</small>}</td>
          <td>{formatVnd(row.originalPrice)}</td><td>{box("Giá sale", "salePrice")}</td>
          <td><NumberBox label={"Giảm (%) " + row.sku} step="any"
            value={row.salePrice === "" || !row.originalPrice ? "" : +(100 - 100 * row.salePrice / row.originalPrice).toFixed(2)}
            change={v => update(id, "salePrice", fromPercent(row.originalPrice, v))} /></td>
          <td>{box("Số suất", "quota")}</td><td>{box("Giới hạn", "perCustomerLimit")}</td>
          <td><Button size="sm" variant="ghost" aria-label={"Bỏ " + row.sku} onClick={() => {
            setItems(items.filter(i => i.productId !== id));
            setSelected(selected.filter(key => key !== id));
          }}>Bỏ</Button></td></tr>;
      })}</tbody></table></div>}
  </section>;
}
