import { useState } from "react";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Pagination } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { CATEGORY_META } from "../../../../utils/constants";
import { formatVnd } from "../../../../utils/format";
import { useAdminMutation, useAllAdminProducts } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

const PAGE_SIZE = 12;

/** ADM-04 Tồn kho & Giá — sửa inline 1 dòng (điều chỉnh tồn có lý do + giá). */
export default function InventoryPage() {
  const [keyword, setKeyword] = useState("");
  const [lowOnly, setLowOnly] = useState(false);
  const [page, setPage] = useState(1);
  const [editing, setEditing] = useState(null); // {id, change, reason, price}
  const { data, isLoading } = useAllAdminProducts({ keyword: keyword || undefined, sort: "name,asc" });

  const save = useAdminMutation(async ({ product, change, reason, price }) => {
    if (Number(change)) await adminApi.adjustInventory(product.id, { change: Number(change), reason: reason || "Điều chỉnh thủ công" });
    if (Number(price) !== product.price) await adminApi.updateProduct(product.id, { price: Number(price) });
  }, "Đã cập nhật tồn kho & giá");

  if (isLoading) return <PageLoader />;
  const rows = (data?.items || []).filter((p) => !lowOnly || p.availableQuantity <= 5);
  const paged = rows.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

  return (
    <>
      <AdminPageHeader title="Tồn kho & Giá" description="Điều chỉnh tồn kho luôn kèm lý do và được ghi vào audit log." />
      <div className={styles.toolbar}>
        <div className={styles.search}>
          <Icon name="search" size={16} />
          <input value={keyword} onChange={(e) => {
            setKeyword(e.target.value);
            setPage(1);
          }} placeholder="Tìm tên, SKU..." />
        </div>
        <label className="body-sm" style={{ display: "flex", gap: 6, alignItems: "center" }}>
          <input type="checkbox" checked={lowOnly} onChange={() => {
            setLowOnly((v) => !v);
            setPage(1);
          }} /> Chỉ hiện sắp hết (≤ 5)
        </label>
      </div>
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>SKU</th>
              <th>Sản phẩm</th>
              <th>Danh mục</th>
              <th className={styles.right}>Tồn</th>
              <th className={styles.right}>Giá</th>
              <th>Điều chỉnh</th>
              <th />
            </tr>
          </thead>
          <tbody>
            {paged.map((p) => {
              const e = editing?.product.id === p.id ? editing : null;
              return (
                <tr key={p.id}>
                  <td className={styles.mono}>{p.sku}</td>
                  <td>{p.name}</td>
                  <td>{CATEGORY_META[p.category]?.short}</td>
                  <td className={styles.right}>
                    {p.availableQuantity}{" "}
                    {p.availableQuantity === 0 ? <Badge status="error">Hết</Badge> : p.availableQuantity <= 5 ? <Badge status="warning">Sắp hết</Badge> : null}
                  </td>
                  <td className={styles.right}>
                    {e ? (
                      <input className={styles.select} style={{ width: 120, textAlign: "right" }} value={e.price} onChange={(ev) => setEditing({ ...e, price: ev.target.value.replace(/\D/g, "") })} />
                    ) : (
                      formatVnd(p.price)
                    )}
                  </td>
                  <td>
                    {e ? (
                      <div style={{ display: "flex", gap: 6 }}>
                        <input className={styles.select} style={{ width: 80 }} placeholder="+/-" value={e.change} onChange={(ev) => setEditing({ ...e, change: ev.target.value.replace(/[^\d-]/g, "") })} />
                        <input className={styles.select} placeholder="Lý do (nhập hàng, kiểm kê...)" value={e.reason} onChange={(ev) => setEditing({ ...e, reason: ev.target.value })} />
                      </div>
                    ) : (
                      <span className="text-tertiary">—</span>
                    )}
                  </td>
                  <td>
                    {e ? (
                      <div style={{ display: "flex", gap: 6 }}>
                        <Button size="sm" loading={save.isPending} disabled={Number(e.change) !== 0 && !e.reason.trim()} onClick={() => save.mutate(e, { onSuccess: () => setEditing(null) })}>
                          Lưu
                        </Button>
                        <Button size="sm" variant="ghost" onClick={() => setEditing(null)}>
                          Hủy
                        </Button>
                      </div>
                    ) : (
                      <button className={styles.iconBtn} onClick={() => setEditing({ product: p, change: "", reason: "", price: String(p.price) })} aria-label="Sửa">
                        <Icon name="edit" size={16} />
                      </button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      <div className={styles.footer}>
        <span>{rows.length} sản phẩm</span>
        <Pagination page={page} totalPages={Math.ceil(rows.length / PAGE_SIZE)} onChange={setPage} />
      </div>
    </>
  );
}
