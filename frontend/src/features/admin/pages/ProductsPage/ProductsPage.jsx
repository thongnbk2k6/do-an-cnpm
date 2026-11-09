import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import Modal from "../../../../components/ui/Modal/Modal";
import { Pagination, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useCategories } from "../../../catalog/hooks/useCatalog";
import { formatVnd } from "../../../../utils/format";
import { useAdminMutation, useAllAdminProducts } from "../../hooks/useAdmin";
import ProductEditor from "./ProductEditor";
import styles from "../../components/admin.module.css";

const PAGE_SIZE = 10;

function StockBadge({ p }) {
  if (!p.active) return <Badge status="neutral" icon={false}>Ngừng bán</Badge>;
  if (p.availableQuantity === 0) return <Badge status="error">Hết hàng</Badge>;
  if (p.availableQuantity <= 5) return <Badge status="warning">Sắp hết</Badge>;
  return <Badge status="success">Đang bán</Badge>;
}

/** ADM-02 Danh sách sản phẩm (chọn nhiều + kích hoạt/ngừng bán có xác nhận) + ADM-03 form sửa. */
export default function ProductsPage() {
  const [params] = useSearchParams();
  const [keyword, setKeyword] = useState(params.get("keyword") || "");
  const [category, setCategory] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(1);
  const [selected, setSelected] = useState([]);
  const [confirm, setConfirm] = useState(null); // {ids, active}
  const [editing, setEditing] = useState(null); // product | "new"
  const [deleting, setDeleting] = useState(null);
  const { data: categories = [] } = useCategories();
  const { data, isLoading } = useAllAdminProducts({ keyword: keyword || undefined, category: category || undefined });
  const setActive = useAdminMutation(({ ids, active }) => Promise.all(ids.map((id) => adminApi.setProductStatus(id, active))), "Đã cập nhật trạng thái");
  const remove = useAdminMutation((id) => adminApi.deleteProduct(id), "Đã xóa sản phẩm");

  if (isLoading) return <PageLoader />;
  const all = (data?.items || []).filter((p) => !status || (status === "active" ? p.active : status === "inactive" ? !p.active : p.availableQuantity <= 5));
  const paged = all.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);
  const toggle = (id) => setSelected((s) => (s.includes(id) ? s.filter((x) => x !== id) : [...s, id]));
  const allOnPage = paged.length > 0 && paged.every((p) => selected.includes(p.id));

  const exportCsv = (rows) => {
    const csv = ["sku,name,category,price,quantity,active", ...rows.map((p) => [p.sku, `"${p.name}"`, p.category, p.price, p.availableQuantity, p.active].join(","))].join("\n");
    const a = document.createElement("a");
    a.href = URL.createObjectURL(new Blob([csv], { type: "text/csv" }));
    a.download = "products.csv";
    a.click();
  };

  return (
    <>
      <AdminPageHeader
        title="Sản phẩm"
        actions={
          <>
            <Button variant="secondary" onClick={() => exportCsv(all)}>
              Xuất CSV
            </Button>
            <Button icon="plus" onClick={() => setEditing("new")}>
              Thêm sản phẩm
            </Button>
          </>
        }
      />
      <div className={styles.toolbar}>
        <div className={styles.search}>
          <Icon name="search" size={16} />
          <input
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(1);
            }}
            placeholder="Tìm tên, SKU..."
          />
        </div>
        <select className={styles.select} value={category} onChange={(e) => {
            setCategory(e.target.value);
            setPage(1);
          }}>
          <option value="">Danh mục: Tất cả</option>
          {categories.map((c) => (
            <option key={c.code} value={c.code}>
              {c.name}
            </option>
          ))}
        </select>
        <select className={styles.select} value={status} onChange={(e) => {
            setStatus(e.target.value);
            setPage(1);
          }}>
          <option value="">Trạng thái: Tất cả</option>
          <option value="active">Đang bán</option>
          <option value="inactive">Ngừng bán</option>
          <option value="low">Sắp hết / hết hàng</option>
        </select>
      </div>

      {selected.length > 0 && (
        <div className={styles.bulk}>
          <strong>{selected.length} sản phẩm đã chọn</strong>
          <button onClick={() => setConfirm({ ids: selected, active: true })}>Kích hoạt</button>
          <button onClick={() => setConfirm({ ids: selected, active: false })}>Ngừng bán</button>
          <button onClick={() => exportCsv(all.filter((p) => selected.includes(p.id)))}>Xuất CSV</button>
          <button onClick={() => setSelected([])} style={{ marginLeft: "auto" }}>
            Bỏ chọn
          </button>
        </div>
      )}

      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th style={{ width: 40 }}>
                <Checkbox checked={allOnPage} onChange={() => setSelected(allOnPage ? selected.filter((id) => !paged.some((p) => p.id === id)) : [...new Set([...selected, ...paged.map((p) => p.id)])])} />
              </th>
              <th>Sản phẩm</th>
              <th>SKU</th>
              <th>Danh mục</th>
              <th className={styles.right}>Giá</th>
              <th className={styles.right}>Tồn</th>
              <th>Trạng thái</th>
              <th />
            </tr>
          </thead>
          <tbody>
            {paged.map((p) => (
              <tr key={p.id}>
                <td>
                  <Checkbox checked={selected.includes(p.id)} onChange={() => toggle(p.id)} />
                </td>
                <td>
                  <span className={styles.productCell}>
                    <ProductImage src={p.imageUrl} size={32} iconSize={16} />
                    {p.name}
                  </span>
                </td>
                <td className={styles.mono}>{p.sku}</td>
                <td>{categories.find((c) => c.code === p.category)?.name || p.category}</td>
                <td className={styles.right}>{formatVnd(p.price)}</td>
                <td className={styles.right}>{p.availableQuantity}</td>
                <td>
                  <StockBadge p={p} />
                </td>
                <td>
                  <button className={styles.iconBtn} onClick={() => setEditing(p)} aria-label={`Sửa ${p.name}`}>
                    <Icon name="edit" size={16} />
                  </button>
                  <button className={styles.iconBtn} onClick={() => setDeleting(p)} aria-label={`Xóa ${p.name}`}>
                    <Icon name="trash" size={16} />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className={styles.footer}>
        <span>
          Hiển thị {all.length ? (page - 1) * PAGE_SIZE + 1 : 0}–{Math.min(page * PAGE_SIZE, all.length)} / {all.length}
        </span>
        <Pagination page={page} totalPages={Math.ceil(all.length / PAGE_SIZE)} onChange={setPage} />
      </div>

      <Modal
        open={!!confirm}
        onClose={() => setConfirm(null)}
        title={confirm?.active ? `Kích hoạt ${confirm?.ids.length} sản phẩm?` : `Ngừng bán ${confirm?.ids.length} sản phẩm?`}
        icon="alert"
        tone="warning"
        footer={
          <>
            <Button variant="secondary" onClick={() => setConfirm(null)}>
              Hủy
            </Button>
            <Button
              variant={confirm?.active ? "primary" : "danger"}
              loading={setActive.isPending}
              onClick={() =>
                setActive.mutate(confirm, {
                  onSuccess: () => {
                    setConfirm(null);
                    setSelected([]);
                  },
                })
              }
            >
              Xác nhận
            </Button>
          </>
        }
      >
        {confirm?.active
          ? "Sản phẩm sẽ hiển thị lại trên cửa hàng và có thể được chọn trong PC Builder."
          : "Sản phẩm sẽ bị ẩn khỏi cửa hàng. Các build đã lưu có sản phẩm này sẽ hiện cảnh báo “ngừng kinh doanh”; đơn đã đặt không bị ảnh hưởng."}
      </Modal>

      {editing && <ProductEditor product={editing === "new" ? null : editing} categories={categories} onClose={() => setEditing(null)} />}
      <Modal open={!!deleting} onClose={() => setDeleting(null)} title="Xóa sản phẩm?" tone="warning" icon="alert"
        footer={<><Button variant="secondary" onClick={() => setDeleting(null)}>Hủy</Button><Button variant="danger" loading={remove.isPending} onClick={() => remove.mutate(deleting.id, { onSuccess: () => { setSelected((ids) => ids.filter((id) => id !== deleting.id)); setDeleting(null); } })}>Xóa</Button></>}>
        <p>Xóa “{deleting?.name}”? Nếu sản phẩm đã có trong giỏ hàng, đơn hàng, cấu hình hoặc lịch sử kho thì không thể xóa; hãy dùng chức năng ngừng bán.</p>
      </Modal>
    </>
  );
}
