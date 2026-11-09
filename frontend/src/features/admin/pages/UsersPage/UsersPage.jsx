import { useState } from "react";
import Button from "../../../../components/ui/Button/Button";
import Input from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useAuth } from "../../../auth/AuthContext";
import { ROLE_LABEL } from "../../../../utils/constants";
import { useAdminMutation, useStaff } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Người dùng & Vai trò (Owner): danh sách nhân viên, tạo staff, đổi vai trò. */
export default function UsersPage() {
  const { user: me } = useAuth();
  const { data, isLoading } = useStaff({ page: 0, size: 100 });
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ fullName: "", email: "", password: "" });
  const create = useAdminMutation((d) => adminApi.createStaff(d), "Đã tạo tài khoản nhân viên");
  const setRole = useAdminMutation(({ id, role }) => adminApi.updateStaffRole(id, role), "Đã đổi vai trò");

  if (isLoading) return <PageLoader />;
  return (
    <>
      <AdminPageHeader title="Người dùng & Vai trò" actions={<Button icon="plus" onClick={() => setOpen(true)}>Thêm nhân viên</Button>} />
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>Họ tên</th>
              <th>Email</th>
              <th>Vai trò</th>
            </tr>
          </thead>
          <tbody>
            {(data?.items || []).map((u) => (
              <tr key={u.id}>
                <td>{u.fullName}</td>
                <td>{u.email}</td>
                <td>
                  <select className={styles.select} value={u.role} disabled={u.id === me?.id} onChange={(e) => setRole.mutate({ id: u.id, role: e.target.value })}>
                    {["STAFF", "OWNER"].map((r) => (
                      <option key={r} value={r}>
                        {ROLE_LABEL[r]}
                      </option>
                    ))}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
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
