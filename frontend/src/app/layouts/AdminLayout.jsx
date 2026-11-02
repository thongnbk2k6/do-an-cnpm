import { Fragment } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import logoCpu from '../../assets/icons/admin-logo-cpu.svg';
import userIcon from '../../assets/icons/admin-user.svg';
import searchIcon from '../../assets/icons/admin-search.svg';
import bellIcon from '../../assets/icons/admin-bell.svg';
import { useCrumbs } from './useCrumbs.js';
import styles from './AdminLayout.module.css';

// Figma: Dashboard/Báo cáo, Người dùng & Vai trò, Audit log chỉ dành cho Owner. Ẩn menu chỉ là UX, backend vẫn phải chặn.
const NAV_ITEMS = [
  { to: '/admin', label: 'Dashboard', end: true },
  { to: '/admin/products', label: 'Sản phẩm' },
  { to: '/admin/categories', label: 'Danh mục & Thuộc tính' },
  { to: '/admin/inventory', label: 'Tồn kho & Giá' },
  { to: '/admin/compatibility-rules', label: 'Quy tắc tương thích' },
  { to: '/admin/orders', label: 'Đơn hàng' },
  { to: '/admin/promotions', label: 'Khuyến mãi' },
  { to: '/admin/users', label: 'Người dùng & Vai trò' },
  { to: '/admin/audit-log', label: 'Audit log' },
];

// Nhân viên mẫu như Figma; thay bằng người đăng nhập thật khi frontend auth xong.
const DEMO_STAFF = { fullName: 'Trần B', role: 'Staff' };

/** Figma "Admin Sidebar" (19:116) + top bar đỏ. */
export default function AdminLayout() {
  const crumbs = useCrumbs();
  return (
    <div className={styles.shell}>
      <aside className={styles.sidebar}>
        <div className={styles.logo}>
          <img src={logoCpu} alt="" width="22" height="22" />
          <span className="text-label-strong">SMART PC Admin</span>
        </div>
        <nav className={styles.nav} aria-label="Quản trị">
          {NAV_ITEMS.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.end}
              className={({ isActive }) => `${styles.item} ${isActive ? styles.active : ''}`}>
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className={styles.user}>
          <img src={userIcon} alt="" width="18" height="18" />
          {DEMO_STAFF.fullName} · {DEMO_STAFF.role}
        </div>
      </aside>
      <div className={styles.main}>
        <div className={styles.topBar}>
          <nav aria-label="Breadcrumb" className={styles.crumbs}>
            {crumbs.map((crumb, index) => (
              <Fragment key={crumb.to}>
                {index > 0 && <span aria-hidden="true">/</span>}
                <span aria-current={index === crumbs.length - 1 ? 'page' : undefined}>{crumb.label}</span>
              </Fragment>
            ))}
          </nav>
          <label className={styles.search}>
            <img src={searchIcon} alt="" width="16" height="16" />
            <span className="visually-hidden">Tìm kiếm</span>
            <input type="search" placeholder="Tìm đơn, sản phẩm, SKU..." className={styles.searchInput} />
          </label>
          <button type="button" className={styles.iconButton} aria-label="Thông báo">
            <img src={bellIcon} alt="" width="20" height="20" />
          </button>
        </div>
        <main className={styles.content}><Outlet /></main>
      </div>
    </div>
  );
}
