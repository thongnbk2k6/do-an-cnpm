import { useState } from "react";
import Badge from "../../../../components/ui/Badge/Badge";
import Button from "../../../../components/ui/Button/Button";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import Input from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { ROLE_LABEL } from "../../../../utils/constants";
import { useAdminMutation, useStaff } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Quyền Owner cấp/thu được (backend: StaffPermission.GRANTABLE). Quyền mặc định của nhân viên không chỉnh ở đây. */
const GRANTABLE = [
  { value: "FLASH_SALE_MANAGE", label: "Flash sale", hint: "Tạo, công bố, kết thúc sớm, hủy chiến dịch" },
  { value: "CRM_MARKETING", label: "CRM & email marketing", hint: "Xem dữ liệu khách, duyệt và gửi thông báo, chiến dịch email" },
];
const PERMISSION_LABEL = {
  FLASH_SALE_MANAGE: "Flash sale",
  CRM_MARKETING: "CRM",
  PRODUCT_MANAGE: "Sản phẩm",
  INVENTORY_MANAGE: "Tồn kho",
  ORDER_MANAGE: "Đơn hàng",
  REPORT_VIEW: "Báo cáo",
  STAFF_MANAGE: "Nhân viên",
};
const isGrantable = (p) => GRANTABLE.some((g) => g.value === p);

/** Người dùng & Vai trò (Owner): danh sách nhân viên, tạo staff, cấp quyền flash sale / CRM. */
export default function UsersPage() {
  const { data, isLoading } = useStaff({ page: 0, size: 100 });
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ fullName: "", email: "", password: "" });
  const [editing, setEditing] = useState(null); // { id, fullName, permissions: Set }
  const create = useAdminMutation((d) => adminApi.createStaff(d), "Đã tạo tài khoản nhân viên");
  const savePermissions = useAdminMutation(({ id, permissions }) => adminApi.updateStaffPermissions(id, permissions), "Đã cập nhật quyền");

  const toggle = (value) => {
    const next = new Set(editing.permissions);
    next.has(value) ? next.delete(value) : next.add(value);
    setEditing({ ...editing, permissions: next });
  };

  if (isLoading) return <PageLoader />;
  return (
    <>
      <AdminPageHeader
        title="Người dùng & Vai trò"
        description="Nhân viên mới có quyền sản phẩm, tồn kho và đơn hàng. Quyền Flash sale và CRM do Owner cấp riêng."
        actions={<Button icon="plus" onClick={() => setOpen(true)}>Thêm nhân viên</Button>}
      />
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>Họ tên</th>
              <th>Email</th>
              <th>Vai trò</th>
              <th>Quyền</th>
              <th />
            </tr>
          </thead>
          <tbody>
            {(data?.items || []).map((u) => (
              <tr key={u.id}>
                <td>{u.fullName}</td>
                <td>{u.email}</td>
                <td>{ROLE_LABEL[u.role] || u.role}</td>
                <td>
                  <div style={{ display: "flex", flexWrap: "wrap", gap: 4 }}>
                    {(u.permissions || []).map((p) => (
                      <Badge key={p} status={isGrantable(p) ? "info" : "neutral"} icon={false}>
                        {PERMISSION_LABEL[p] || p}
                      </Badge>
                    ))}
                  </div>
                </td>
                <td>
                  <Button
                    size="sm"
                    variant="secondary"
                    icon="shield"
                    onClick={() => setEditing({ id: u.id, fullName: u.fullName, permissions: new Set((u.permissions || []).filter(isGrantable)) })}
                  >
                    Phân quyền
                  </Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal
        open={!!editing}
        onClose={() => setEditing(null)}
        title={editing ? `Phân quyền: ${editing.fullName}` : ""}
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)}>
              Hủy
            </Button>
            <Button
              loading={savePermissions.isPending}
              onClick={() => savePermissions.mutate({ id: editing.id, permissions: [...editing.permissions] }, { onSuccess: () => setEditing(null) })}
            >
              Lưu
            </Button>
          </>
        }
      >
        {editing && (
          <div className={styles.stack}>
            {GRANTABLE.map((g) => (
              <div key={g.value}>
                <Checkbox label={g.label} checked={editing.permissions.has(g.value)} onChange={() => toggle(g.value)} />
                <div style={{ fontSize: 13, color: "var(--color-text-muted, #6b7280)", marginLeft: 28 }}>{g.hint}</div>
              </div>
            ))}
            <div style={{ fontSize: 13, color: "var(--color-text-muted, #6b7280)" }}>Nhân viên cần tải lại trang để menu cập nhật.</div>
          </div>
        )}
      </Modal>

      <Modal
        open={open}
        onClose={() => setOpen(false)}
        title="Thêm nhân viên"
        footer={
          <>
            <Button variant="secondary" onClick={() => setOpen(false)}>
              Hủy
            </Button>
            <Button
              loading={create.isPending}
              disabled={!form.fullName || !form.email || form.password.length < 8}
              onClick={() => create.mutate(form, { onSuccess: () => {
                    setOpen(false);
                    setForm({ fullName: "", email: "", password: "" });
                  } })}
            >
              Tạo
            </Button>
          </>
        }
      >
        <div className={styles.stack}>
          <Input label="Họ tên" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
          <Input label="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <Input label="Mật khẩu tạm" type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} hint="≥ 8 ký tự" />
        </div>
      </Modal>
    </>
  );
}
