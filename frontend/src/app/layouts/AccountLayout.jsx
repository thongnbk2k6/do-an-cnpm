import { NavLink, Outlet } from 'react-router-dom';
import Breadcrumb from '../../shared/components/Breadcrumb.jsx';
import { useCrumbs } from './useCrumbs.js';
import styles from './AccountLayout.module.css';

const NAV_ITEMS = [
  { to: '/account/profile', label: 'Hồ sơ' },
  { to: '/account/addresses', label: 'Địa chỉ' },
  { to: '/account/security', label: 'Bảo mật' },
  { to: '/account/orders', label: 'Đơn hàng' },
  { to: '/account/builds', label: 'Build đã lưu' },
];

// Người dùng mẫu như Figma; thay bằng người đăng nhập thật khi frontend auth (slice A) xong.
const DEMO_USER = { fullName: 'Nguyễn Văn A', email: 'nguyenvana@email.com' };

/** Figma "Account Nav" (19:98) + breadcrumb "Tài khoản / …". Nằm bên trong CustomerLayout. */
export default function AccountLayout() {
  const crumbs = useCrumbs();
  return (
    <div className={`container ${styles.body}`}>
      <Breadcrumb items={crumbs} />
      <div className={styles.main}>
        <nav className={styles.nav} aria-label="Tài khoản">
          <div className={styles.profile}>
            <span className={styles.avatar} aria-hidden="true" />
            <span className={styles.who}>
              <span className="text-label-strong">{DEMO_USER.fullName}</span>
              <span className="text-caption text-tertiary">{DEMO_USER.email}</span>
            </span>
          </div>
          {NAV_ITEMS.map((item) => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => `${styles.item} ${isActive ? styles.active : ''}`}>
              {item.label}
            </NavLink>
          ))}
          <button type="button" className={`${styles.item} ${styles.logout}`}>Đăng xuất</button>
        </nav>
        <div className={styles.content}><Outlet /></div>
      </div>
    </div>
  );
}
