import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import Input from "../../../components/ui/Input/Input";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import { Alert } from "../../../components/ui/misc/misc";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import AuthLayout from "../components/AuthLayout";
import { useAuth } from "../AuthContext";
import styles from "./auth.module.css";

const PASSWORD_RULES = [
  { label: "≥ 8 ký tự", test: (p) => p.length >= 8 },
  { label: "Có chữ", test: (p) => /[a-zA-Z]/.test(p) },
  { label: "Có số", test: (p) => /\d/.test(p) },
];

function validate(f) {
  const e = {};
  if (!f.fullName.trim()) e.fullName = "Vui lòng nhập họ tên.";
  if (!/^\S+@\S+\.\S+$/.test(f.email)) e.email = "Email không hợp lệ.";
  if (!PASSWORD_RULES.every((r) => r.test(f.password))) e.password = "Mật khẩu cần ≥ 8 ký tự, có chữ và số.";
  if (f.confirm !== f.password) e.confirm = "Mật khẩu nhập lại không khớp.";
  if (!f.agree) e.agree = "Bạn cần đồng ý điều khoản.";
  return e;
}

/** AUTH-02 Đăng ký — validate từng ô ngay khi rời ô (touched). */
export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [params] = useSearchParams();
  const [form, setForm] = useState({ fullName: "", email: "", password: "", confirm: "", agree: false });
  const [touched, setTouched] = useState({});
  const [serverError, setServerError] = useState("");
  const [loading, setLoading] = useState(false);
  const errors = validate(form);
  const show = (k) => (touched[k] ? errors[k] : undefined);
  const bind = (k) => ({
    value: form[k],
    onChange: (e) => setForm({ ...form, [k]: e.target.value }),
    onBlur: () => setTouched((t) => ({ ...t, [k]: true })),
    error: show(k),
  });

  const submit = async (e) => {
    e.preventDefault();
    setTouched({ fullName: true, email: true, password: true, confirm: true, agree: true });
    if (Object.keys(errors).length) return;
    setServerError("");
    setLoading(true);
    try {
      await register({ fullName: form.fullName.trim(), email: form.email.trim(), password: form.password });
      toast.success("Tạo tài khoản thành công");
      navigate(params.get("redirect") || "/", { replace: true });
    } catch (err) {
      setServerError(err.status === 409 ? "Email này đã được đăng ký. Hãy đăng nhập hoặc dùng email khác." : err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      heading="Tạo tài khoản để lưu build và theo dõi đơn"
      benefits={["Lưu không giới hạn build, mở lại trên mọi thiết bị", "Build đang làm được giữ lại sau khi đăng ký", "Theo dõi đơn hàng và lịch sử mua"]}
      showImage={false}
    >
      <div>
        <h2 className={styles.title}>Đăng ký</h2>
        <p className="body-sm text-secondary">Chỉ mất 30 giây.</p>
      </div>
      {serverError && <Alert tone="error">{serverError}</Alert>}
      <form className={styles.form} onSubmit={submit} noValidate>
        <Input label="Họ và tên" placeholder="Nguyễn Văn A" autoComplete="name" {...bind("fullName")} />
        <Input label="Email" type="email" placeholder="you@example.com" autoComplete="email" {...bind("email")} />
        <Input label="Mật khẩu" type="password" placeholder="Tối thiểu 8 ký tự" autoComplete="new-password" {...bind("password")} />
        <ul className={styles.rules}>
          {PASSWORD_RULES.map((r) => (
            <li key={r.label} className={r.test(form.password) ? styles.pass : ""}>
              {r.test(form.password) ? "✓" : "•"} {r.label}
            </li>
          ))}
        </ul>
        <Input label="Nhập lại mật khẩu" type="password" placeholder="••••••••" autoComplete="new-password" {...bind("confirm")} />
        <div>
          <Checkbox
            label="Tôi đồng ý với Điều khoản & Chính sách bảo mật"
            checked={form.agree}
            onChange={() => {
              setForm({ ...form, agree: !form.agree });
              setTouched((t) => ({ ...t, agree: true }));
            }}
          />
          {show("agree") && <p className="caption" style={{ color: "var(--color-status-error)", marginTop: 4 }}>{errors.agree}</p>}
        </div>
        <Button type="submit" block loading={loading}>
          Tạo tài khoản
        </Button>
      </form>
      <p className={styles.switch}>
        Đã có tài khoản?{" "}
        <Link to={`/login${params.get("redirect") ? `?redirect=${encodeURIComponent(params.get("redirect"))}` : ""}`} className={styles.strongLink}>
          Đăng nhập
        </Link>
      </p>
    </AuthLayout>
  );
}
