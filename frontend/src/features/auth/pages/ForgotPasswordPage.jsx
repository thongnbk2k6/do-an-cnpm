import { useState } from "react";
import { Link } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import Input from "../../../components/ui/Input/Input";
import Icon from "../../../components/ui/Icon/Icon";
import { Alert } from "../../../components/ui/misc/misc";
import { authApi } from "../../../api/authApi";
import AuthLayout from "../components/AuthLayout";
import styles from "./auth.module.css";

/** AUTH-03 Quên mật khẩu. TODO(backend): chưa có endpoint, hiện chỉ chạy với mock. */
export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (!/^\S+@\S+\.\S+$/.test(email)) return setError("Email không hợp lệ.");
    setError("");
    setLoading(true);
    try {
      await authApi.forgotPassword(email);
      setSent(true);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout heading="Lấy lại quyền truy cập tài khoản" benefits={["Liên kết đặt lại có hiệu lực 30 phút", "Build và đơn hàng của bạn vẫn được giữ nguyên"]}>
      {sent ? (
        <div className={styles.success}>
          <Icon name="mail" size={40} />
          <h2 className="h2">Kiểm tra email của bạn</h2>
          <p className="body-sm text-secondary">
            Nếu <strong>{email}</strong> đã đăng ký, chúng tôi đã gửi liên kết đặt lại mật khẩu.
          </p>
          <Button variant="secondary" onClick={() => setSent(false)}>
            Gửi lại
          </Button>
          <Link to="/login" className={styles.strongLink}>
            ← Quay lại đăng nhập
          </Link>
        </div>
      ) : (
        <>
          <div>
            <h2 className={styles.title}>Quên mật khẩu</h2>
            <p className="body-sm text-secondary">Nhập email đã đăng ký, chúng tôi sẽ gửi liên kết đặt lại mật khẩu.</p>
          </div>
          {error && <Alert tone="error">{error}</Alert>}
          <form className={styles.form} onSubmit={submit} noValidate>
            <Input label="Email" type="email" placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} />
            <Button type="submit" block loading={loading}>
              Gửi liên kết đặt lại
            </Button>
          </form>
          <p className={styles.switch}>
            <Link to="/login" className={styles.strongLink}>
              ← Quay lại đăng nhập
            </Link>
          </p>
        </>
      )}
    </AuthLayout>
  );
}
