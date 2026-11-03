import { Link, NavLink, useNavigate } from 'react-router-dom';
import logoCpu from '../../assets/icons/header-logo-cpu.svg';
import listIcon from '../../assets/icons/header-list.svg';
import searchIcon from '../../assets/icons/header-search.svg';
import helpIcon from '../../assets/icons/header-help.svg';
import cpuIcon from '../../assets/icons/header-cpu.svg';
import truckIcon from '../../assets/icons/header-truck.svg';
import cartIcon from '../../assets/icons/header-cart.svg';
import userIcon from '../../assets/icons/header-user.svg';
import navCpu from '../../assets/icons/nav-cpu.svg';
import navSparkle from '../../assets/icons/nav-sparkle.svg';
import navBolt from '../../assets/icons/nav-bolt.svg';
import navInfo from '../../assets/icons/nav-info.svg';
import navShield from '../../assets/icons/nav-shield.svg';
import navTruck from '../../assets/icons/nav-truck.svg';
import styles from './SiteHeader.module.css';

const SUB_NAV = [
  { to: '/builder', label: 'Build PC thủ công', icon: navCpu },
  { to: '/build-with-ai', label: 'Build with AI', icon: navSparkle, accent: true },
  { to: '/deals', label: 'Deals hot', icon: navBolt },
  { to: '/guides', label: 'PC Guides', icon: navInfo },
  { to: '/warranty', label: 'Tra cứu bảo hành', icon: navShield },
  { to: '/shipping-policy', label: 'Chính sách giao hàng', icon: navTruck },
];

function IconLink({ to, icon, caption, label, children }) {
  return (
    <Link to={to} className={styles.iconLink}>
      <img src={icon} alt="" width="22" height="22" />
      <span className={styles.twoLine}>
        <span className="text-caption">{caption}</span>
        <span className="text-label-strong">{label}</span>
      </span>
      {children}
    </Link>
  );
}

/** Figma "Header / GearVN" (49:69): thanh đỏ + hàng link phụ. */
export default function SiteHeader({ cartCount = 0 }) {
  const navigate = useNavigate();

  function handleSearch(event) {
    event.preventDefault();
    const query = new FormData(event.currentTarget).get('q')?.toString().trim();
    if (query) navigate(`/components?q=${encodeURIComponent(query)}`);
  }

  return (
    <header>
      <div className={styles.redBar}>
        <div className={`container ${styles.redBarInner}`}>
          <Link to="/" className={styles.logo}>
            <span className={styles.logoMark}><img src={logoCpu} alt="" width="22" height="22" /></span>
            <span className="text-h3">SMART PC</span>
          </Link>
          <Link to="/components" className={styles.chromeButton}>
            <img src={listIcon} alt="" width="18" height="18" />
            <span className="text-label-strong">Danh mục</span>
          </Link>
          <form role="search" className={styles.search} onSubmit={handleSearch}>
            <label htmlFor="site-search" className="visually-hidden">Tìm sản phẩm</label>
            <input id="site-search" name="q" type="search" placeholder="Bạn cần tìm gì?" className={styles.searchInput} />
            <button type="submit" className={styles.searchButton} aria-label="Tìm kiếm">
              <img src={searchIcon} alt="" width="18" height="18" />
            </button>
          </form>
          <a href="tel:1900xxxx" className={styles.iconLink}>
            <img src={helpIcon} alt="" width="22" height="22" />
            <span className={styles.twoLine}>
              <span className="text-caption">Hotline</span>
              <span className="text-label-strong">1900.xxxx</span>
            </span>
          </a>
          <IconLink to="/builder" icon={cpuIcon} caption="Xây dựng" label="Build PC" />
          <IconLink to="/account/orders" icon={truckIcon} caption="Tra cứu" label="đơn hàng" />
          <IconLink to="/cart" icon={cartIcon} caption="Giỏ" label="hàng">
            {cartCount > 0 && <span className={styles.count} aria-label={`${cartCount} sản phẩm`}>{cartCount}</span>}
          </IconLink>
          <Link to="/login" className={styles.chromeButton}>
            <img src={userIcon} alt="" width="18" height="18" />
            <span className="text-label-strong">Đăng nhập</span>
          </Link>
        </div>
      </div>
      <nav className={styles.subNav} aria-label="Danh mục nhanh">
        <div className={`container ${styles.subNavInner}`}>
          {SUB_NAV.map((item) => (
            <NavLink key={item.to} to={item.to} className={`${styles.subNavItem} ${item.accent ? styles.accent : ''}`}>
              <img src={item.icon} alt="" width="16" height="16" />
              {item.label}
            </NavLink>
          ))}
        </div>
      </nav>
    </header>
  );
}
