import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import Button from "../../../components/ui/Button/Button";
import Input from "../../../components/ui/Input/Input";
import { Card } from "../../../components/ui/misc/misc";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { accountApi } from "../../../api/accountApi";
import { useAuth } from "../../auth/AuthContext";
import AccountTabs from "../components/AccountTabs";
import styles from "./account.module.css";

/** ACC-03 Tab Bảo mật: đổi mật khẩu, đăng xuất mọi thiết bị. */
export default function SecurityPage() {
  const toast = useToast();
  const { logout } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ currentPassword: "", newPassword: "", confirm: "" });
  const [error, setError] = useState({});

  const change = useMutation({
    mutationFn: accountApi.changePassword,
    onSuccess: async () => {
      // Backend thu hồi mọi phiên sau khi đổi mật khẩu → đăng nhập lại bằng mật khẩu mới.
      toast.success("Đã đổi mật khẩu. Vui lòng đăng nhập lại.");
      await logout();
      navigate("/login");
    },
    onError: (e) => setError({ currentPassword: e.message }),
  });

  const submit = (e) => {
    e.preventDefault();
    const err = {};
    if (!form.currentPassword) err.currentPassword = "Nhập mật khẩu hiện tại.";
    if (form.newPassword.length < 8 || !/\d/.test(form.newPassword) || !/[a-zA-Z]/.test(form.newPassword)) err.newPassword = "Mật khẩu cần ≥ 8 ký tự, có chữ và số.";
    if (form.confirm !== form.newPassword) err.confirm = "Mật khẩu nhập lại không khớp.";
    setError(err);
    if (!Object.keys(err).length) change.mutate({ currentPassword: form.currentPassword, newPassword: form.newPassword });
  };

  const bind = (k) => ({ value: form[k], onChange: (e) => setForm({ ...form, [k]: e.target.value }), error: error[k], type: "password" });

  return (
    <>
      <AccountTabs />
      <Card>
        <form className={styles.form} onSubmit={submit} noValidate>
          <h2 className="h3">Đổi mật khẩu</h2>
          <Input label="Mật khẩu hiện tại" autoComplete="current-password" {...bind("currentPassword")} />
          <Input label="Mật khẩu mới" autoComplete="new-password" {...bind("newPassword")} hint="≥ 8 ký tự, có chữ và số" />
          <Input label="Nhập lại mật khẩu mới" autoComplete="new-password" {...bind("confirm")} />
          <div>
            <Button type="submit" loading={change.isPending}>
              Cập nhật mật khẩu
            </Button>
          </div>
        </form>
      </Card>
      <Card>
        <div className={styles.sessionRow}>
          <div>
            <h2 className="h3">Đăng xuất khỏi mọi thiết bị</h2>
            <p className="body-sm text-secondary">Thu hồi refresh token ở tất cả trình duyệt đang đăng nhập.</p>
          </div>
          <Button
            variant="secondary"
            onClick={async () => {
              try {
                await accountApi.logoutEverywhere();
              } catch (e) {
                toast.error(e.message);
                return;
              }
              await logout();
              navigate("/login");
            }}
          >
            Đăng xuất tất cả
          </Button>
        </div>
      </Card>
    </>
  );
}
