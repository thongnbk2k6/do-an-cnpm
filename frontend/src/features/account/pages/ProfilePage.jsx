import { useEffect, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import Button from "../../../components/ui/Button/Button";
import Input from "../../../components/ui/Input/Input";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import { Card } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { accountApi } from "../../../api/accountApi";
import { tokenStore } from "../../../api/tokenStore";
import AccountTabs from "../components/AccountTabs";
import { useProfile } from "../hooks/useAccount";
import styles from "./account.module.css";

/** ACC-01 Tab Hồ sơ. */
export default function ProfilePage() {
  const { data: profile, isLoading } = useProfile();
  const qc = useQueryClient();
  const toast = useToast();
  const [form, setForm] = useState({ fullName: "", phone: "" });
  const [notify, setNotify] = useState({ order: true, promo: false });

  useEffect(() => {
    if (profile) setForm({ fullName: profile.fullName || "", phone: profile.phone || "" });
  }, [profile]);

  const save = useMutation({
    mutationFn: accountApi.updateProfile,
    onSuccess: (me) => {
      qc.setQueryData(["me"], me);
      const s = tokenStore.get();
      if (s) tokenStore.set({ ...s, user: { ...s.user, fullName: me.fullName } });
      toast.success("Đã lưu hồ sơ");
    },
    onError: (e) => toast.error(e.message),
  });

  if (isLoading) return <PageLoader />;

  return (
    <>
      <AccountTabs />
      <Card>
        <form
          className={styles.form}
          onSubmit={(e) => {
            e.preventDefault();
            save.mutate(form);
          }}
        >
          <Input label="Họ và tên" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
          <div className={styles.row2}>
            <Input label="Email" value={profile?.email || ""} disabled hint="Email dùng để đăng nhập, không thể thay đổi." />
            <Input label="Số điện thoại" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="0901 234 567" />
          </div>
          <div className={styles.section}>
            <strong>Nhận thông báo</strong>
            <Checkbox label="Cập nhật trạng thái đơn hàng qua email" checked={notify.order} onChange={() => setNotify({ ...notify, order: !notify.order })} />
            <Checkbox label="Khuyến mãi & gợi ý build mới" checked={notify.promo} onChange={() => setNotify({ ...notify, promo: !notify.promo })} />
          </div>
          <div>
            <Button type="submit" loading={save.isPending}>
              Lưu thay đổi
            </Button>
          </div>
        </form>
      </Card>
    </>
  );
}
