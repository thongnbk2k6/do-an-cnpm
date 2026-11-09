import { useState } from "react";
import Button from "../../../../components/ui/Button/Button";
import Input from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useCategories } from "../../../catalog/hooks/useCatalog";
import { SPEC_LABELS } from "../../../../utils/format";
import { useAdminMutation, useAllAdminProducts } from "../../hooks/useAdmin";
import { useQueryClient } from "@tanstack/react-query";
import styles from "../../components/admin.module.css";

/** ADM-13 Danh mục & Thuộc tính (schema thông số suy ra từ sản phẩm hiện có). */
export default function CategoriesPage() {
  const { data: categories = [], isLoading } = useCategories();
  const { data: productPage } = useAllAdminProducts();
  const products = productPage?.items || [];
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ code: "", name: "" });
  const [editing, setEditing] = useState(null);
  const [deleting, setDeleting] = useState(null);
  const create = useAdminMutation((d) => adminApi.createCategory(d), "Đã thêm danh mục");
  const update = useAdminMutation(({ id, name }) => adminApi.updateCategory(id, { name }), "Đã cập nhật danh mục");
  const remove = useAdminMutation((id) => adminApi.deleteCategory(id), "Đã xóa danh mục");
  const refreshCategories = () => qc.invalidateQueries({ queryKey: ["categories"] });

  if (isLoading) return <PageLoader />;

  const schema = (code) => [...new Set(products.filter((p) => p.category === code).flatMap((p) => Object.keys(p.specifications || {})))];

  return (
    <>
      <AdminPageHeader title="Danh mục & Thuộc tính" actions={<Button icon="plus" onClick={() => setOpen(true)}>Thêm danh mục</Button>} />
      <p className="body-sm text-secondary">Thuộc tính được tổng hợp từ thông số của sản phẩm. Để thêm, sửa hoặc xóa thuộc tính, mở Sản phẩm và sửa sản phẩm tương ứng.</p>
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Tên</th>
              <th className={styles.right}>Sản phẩm</th>
              <th>Thuộc tính (schema)</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {categories.map((c) => (
              <tr key={c.id}>
                <td className={styles.mono}>{c.code}</td>
                <td>{c.name}</td>
                <td className={styles.right}>{products.filter((p) => p.category === c.code).length}</td>
                <td className="body-sm text-secondary">{schema(c.code).map((k) => SPEC_LABELS[k] || k).join(" · ") || "—"}</td>
                <td>
                  <Button size="sm" variant="ghost" onClick={() => setEditing({ ...c })}>Sửa</Button>{" "}
                  <Button size="sm" variant="ghost" onClick={() => setDeleting(c)}>Xóa</Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Modal
        open={open}
        onClose={() => setOpen(false)}
        title="Thêm danh mục"
        footer={
          <>
            <Button variant="secondary" onClick={() => setOpen(false)}>
              Hủy
            </Button>
            <Button
              loading={create.isPending}
              disabled={!/^[A-Za-z0-9_-]+$/.test(form.code) || !form.name.trim()}
              onClick={() =>
                create.mutate(
                  { code: form.code.toUpperCase(), name: form.name.trim() },
                  {
                    onSuccess: () => {
                      refreshCategories();
                      setOpen(false);
                      setForm({ code: "", name: "" });
                    },
                  }
                )
              }
            >
              Thêm
            </Button>
          </>
        }
      >
        <div className={styles.stack}>
          <Input label="Mã (A-Z, 0-9, _ -)" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} placeholder="MONITOR" />
          <Input label="Tên hiển thị" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Màn hình" />
        </div>
      </Modal>
      <Modal open={!!editing} onClose={() => setEditing(null)} title="Sửa danh mục"
        footer={<><Button variant="secondary" onClick={() => setEditing(null)}>Hủy</Button><Button loading={update.isPending} disabled={!editing?.name.trim()} onClick={() => update.mutate({ id: editing.id, name: editing.name.trim() }, { onSuccess: () => { refreshCategories(); setEditing(null); } })}>Lưu</Button></>}>
        <div className={styles.stack}>
          <Input label="Mã danh mục" value={editing?.code || ""} disabled hint="Mã dùng để kiểm tra tương thích và không thể thay đổi." />
          <Input label="Tên hiển thị" value={editing?.name || ""} onChange={(e) => setEditing({ ...editing, name: e.target.value })} />
        </div>
      </Modal>
      <Modal open={!!deleting} onClose={() => setDeleting(null)} title="Xóa danh mục?" tone="warning" icon="alert"
        footer={<><Button variant="secondary" onClick={() => setDeleting(null)}>Hủy</Button><Button variant="danger" loading={remove.isPending} onClick={() => remove.mutate(deleting.id, { onSuccess: () => { refreshCategories(); setDeleting(null); } })}>Xóa</Button></>}>
        <p>Xóa “{deleting?.name}”? Chỉ xóa được danh mục chưa có sản phẩm, kể cả sản phẩm đã ngừng bán.</p>
      </Modal>
    </>
  );
}
