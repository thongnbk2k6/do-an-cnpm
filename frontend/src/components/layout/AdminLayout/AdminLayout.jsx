import { Suspense } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import Icon from "../../ui/Icon/Icon";
import { PageLoader } from "../../ui/Spinner/Spinner";
import { useAuth } from "../../../features/auth/AuthContext";
import { ROLE_LABEL } from "../../../utils/constants";
import { USE_MOCK } from "../../../api/httpClient";
import { useCrmAccess } from "../../../features/crm/hooks/useCrm";
import { useSaleAccess } from "../../../features/flashsale/admin/useAdminFlashSales";
import styles from "./AdminLayout.module.css";

/** Item `ownerOnly` chỉ hiện với OWNER (theo mô tả component Admin Sidebar trên Figma). */
const NAV = [
  { to: "/admin", label: "Dashboard", icon: "grid", end: true, ownerOnly: true },
  { to: "/admin/reports", label: "Báo cáo", icon: "list", ownerOnly: true },
  { to: "/admin/products", label: "Sản phẩm", icon: "cpu" },
  { to: "/admin/categories", label: "Danh mục & Thuộc tính", icon: "list" },
  { to: "/admin/inventory", label: "Tồn kho & Giá", icon: "ssd" },
  { to: "/admin/compatibility", label: "Quy tắc tương thích", icon: "link" },
  { to: "/admin/orders", label: "Đơn hàng", icon: "truck" },
  { to: "/admin/payment-reviews", label: "Thanh toán cần xử lý", icon: "shield" },
  { to: "/admin/flash-sales", label: "Flash sale", icon: "bolt", flashSale: true },
  { to: "/admin/crm", label: "CRM khách hàng", icon: "heart", crm: true },
  { to: "/admin/users", label: "Người dùng & Vai trò", icon: "user", ownerOnly: true },
  { to: "/admin/audit", label: "Audit log", icon: "shield", ownerOnly: true },
];

/** Figma: Admin Sidebar (19:116) + vùng nội dung xám. */
export default function AdminLayout() {
  const { user, isOwner, logout } = useAuth();
  const { data: saleAccess } = useSaleAccess(user?.id);
  const { data: crmAccess } = useCrmAccess(!USE_MOCK);   // menu CRM chỉ hiện khi có quyền CRM_MARKETING
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const section = NAV.filter((n) => !n.end).find((n) => pathname.startsWith(n.to));
  const crumbs = section ? [section.label, ...(pathname.split("/").length > 3 ? ["Chi tiết"] : [])] : ["Dashboard"];
  return (
    <div className={styles.shell}>
      <aside className={styles.sidebar}>
        <Link to="/admin" className={styles.logo}>
          <Icon name="cpu" size={22} />
          <span>SMART PC Admin</span>
        </Link>
        <nav className={styles.nav}>
          {NAV.filter((n) => (!n.ownerOnly || isOwner) && (!n.crm || crmAccess?.crm) && (!n.flashSale || saleAccess?.canManage)).map((n) => (
            <NavLink key={n.to} to={n.to} end={n.end} className={({ isActive }) => `${styles.item} ${isActive ? styles.active : ""}`}>
              <Icon name={n.icon} size={18} />
              {n.label}
            </NavLink>
          ))}
        </nav>
        <div className={styles.footer}>
          <Link to="/" className={styles.item}>
            <Icon name="link" size={18} /> Về trang bán hàng
          </Link>
          <div className={styles.user}>
            <Icon name="user" size={18} />
            <span>
              {user?.fullName} · {ROLE_LABEL[user?.role] || user?.role}
            </span>
          </div>
          <button
            className={styles.item}
            onClick={async () => {
              await logout();
              navigate("/login");
            }}
          >
            <Icon name="x" size={18} /> Đăng xuất
          </button>
        </div>
      </aside>
      <div className={styles.body}>
        <header className={styles.topbar}>
          <nav className={styles.crumbs}>
            <Link to="/admin">Admin</Link>
            {crumbs.map((c) => (
              <span key={c}>/ {c}</span>
            ))}
          </nav>
          <form
            className={styles.search}
            onSubmit={(e) => {
              e.preventDefault();
              const q = new FormData(e.currentTarget).get("q");
              navigate(`/admin/products?keyword=${encodeURIComponent(q || "")}`);
            }}
          >
            <Icon name="search" size={16} />
            <input name="q" placeholder="Tìm đơn, sản phẩm, SKU..." />
          </form>
          <button className={styles.bell} aria-label="Thông báo">
            <Icon name="bell" size={20} />
          </button>
        </header>
        <main className={styles.main}>
          <Suspense fallback={<PageLoader />}>
            <Outlet />
          </Suspense>
        </main>
      </div>
    </div>
  );
}

/** Tiêu đề trang admin + vùng nút bên phải. */
export function AdminPageHeader({ title, description, actions, breadcrumb }) {
  return (
    <div className={styles.pageHeader}>
      <div>
        {breadcrumb}
        <h1 className="h2">{title}</h1>
        {description && <p className="body-sm text-secondary">{description}</p>}
      </div>
      {actions && <div className={styles.actions}>{actions}</div>}
    </div>
  );
}
