import { Suspense } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { Breadcrumb } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useAuth } from "../../../auth/AuthContext";
import styles from "./AccountLayout.module.css";

const NAV = [
  { to: "/account/profile", label: "Hồ sơ" },
  { to: "/account/addresses", label: "Địa chỉ" },
  { to: "/account/security", label: "Bảo mật" },
  { to: "/account/orders", label: "Đơn hàng" },
  { to: "/account/builds", label: "Build đã lưu" },
  { to: "/account/watches", label: "Sản phẩm theo dõi" },
];

/** Khung trang tài khoản: Account Nav (Figma 19:98) bên trái + nội dung. */
export default function AccountLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const current = NAV.find((n) => pathname.startsWith(n.to));
  return (
    <div className={styles.page}>
      <Breadcrumb items={[{ label: "Tài khoản", to: "/account" }, { label: current?.label || "" }]} />
      <div className={styles.layout}>
        <aside className={styles.nav}>
          <div className={styles.profile}>
            <span className={styles.avatar}>{user?.fullName?.[0] || "?"}</span>
            <div className={styles.who}>
              <strong>{user?.fullName}</strong>
              <span>{user?.email}</span>
            </div>
          </div>
          {NAV.map((n) => (
            <NavLink key={n.to} to={n.to} className={({ isActive }) => `${styles.item} ${isActive ? styles.active : ""}`}>
              {n.label}
            </NavLink>
          ))}
          <button
            className={`${styles.item} ${styles.logout}`}
            onClick={async () => {
              await logout();
              navigate("/");
            }}
          >
            Đăng xuất
          </button>
        </aside>
        <section className={styles.content}>
          <Suspense fallback={<PageLoader />}>
            <Outlet />
          </Suspense>
        </section>
      </div>
    </div>
  );
}
