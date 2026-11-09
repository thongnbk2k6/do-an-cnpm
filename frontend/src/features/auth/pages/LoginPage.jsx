import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import Input from "../../../components/ui/Input/Input";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import { Alert } from "../../../components/ui/misc/misc";
import { USE_MOCK } from "../../../api/httpClient";
import AuthLayout from "../components/AuthLayout";
import { useAuth } from "../AuthContext";
import styles from "./auth.module.css";

const REDIRECT_HINTS = [
  [/^\/builder/, "Đăng nhập để lưu cấu hình. Build của bạn vẫn được giữ nguyên."],
  [/^\/checkout|^\/cart/, "Đăng nhập để tiếp tục đặt hàng. Giỏ hàng của bạn vẫn được giữ nguyên."],
  [/^\/account/, "Đăng nhập để xem tài khoản và đơn hàng."],
];

/** AUTH-01 Đăng nhập (Default / Return to task / Error). */
export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const redirect = params.get("redirect") || "/";
  const hint = REDIRECT_HINTS.find(([re]) => re.test(redirect))?.[1] || (params.get("redirect") ? "Vui lòng đăng nhập để tiếp tục." : null);

  const [form, setForm] = useState({ email: "", password: "" });
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      const user = await login(form);
      const target = redirect === "/" && user.role !== "CUSTOMER" ? "/admin" : redirect;
      navigate(target, { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      heading="Tài khoản giúp bạn build nhanh hơn"
      benefits={["Lưu nhiều build và mở lại bất cứ lúc nào", "Theo dõi đơn hàng và giao hàng", "Thanh toán nhanh với địa chỉ đã lưu"]}
    >
      {error ? <Alert tone="error">{error}</Alert> : hint ? <Alert tone="warning">{hint}</Alert> : null}
      <div>
        <h2 className={styles.title}>Đăng nhập</h2>
        <p className="body-sm text-secondary">Chào mừng bạn quay lại.</p>
      </div>
      <form className={styles.form} onSubmit={submit} noValidate>
        <Input
          label="Email"
          type="email"
          placeholder="you@example.com"
          autoComplete="email"
          value={form.email}
          onChange={(e) => setForm({ ...form, email: e.target.value })}
          error={error ? " " : undefined}
          required
        />
        <Input
          label="Mật khẩu"
          type="password"
          placeholder="••••••••"
          autoComplete="current-password"
          value={form.password}
          onChange={(e) => setForm({ ...form, password: e.target.value })}
          error={error ? " " : undefined}
          required
        />
        <div className={styles.row}>
          <Checkbox label="Ghi nhớ đăng nhập" checked={remember} onChange={() => setRemember((r) => !r)} />
          <Link to="/forgot-password" className={styles.strongLink}>
            Quên mật khẩu?
          </Link>
        </div>
        <Button type="submit" block loading={loading} disabled={!form.email || !form.password}>
          Đăng nhập
        </Button>
      </form>
      <div className={styles.divider}>hoặc</div>
      <p className={styles.switch}>
        Chưa có tài khoản?{" "}
        <Link to={`/register${params.get("redirect") ? `?redirect=${encodeURIComponent(redirect)}` : ""}`} className={styles.strongLink}>
          Đăng ký
        </Link>
      </p>
      {USE_MOCK && (
        <p className="caption text-tertiary">
          Mock: customer@smartpc.vn / Customer@123 · admin@smartpc.vn / Admin@123 · staff@smartpc.vn / Staff@123
        </p>
      )}
    </AuthLayout>
  );
}
