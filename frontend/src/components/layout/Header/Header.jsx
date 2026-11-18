import { useEffect, useRef, useState } from "react";
import { Link, NavLink, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import Icon from "../../ui/Icon/Icon";
import CategoryMenu from "../CategoryMenu/CategoryMenu";
import { useAuth } from "../../../features/auth/AuthContext";
import { useCartCount } from "../../../features/cart/hooks/useCart";
import styles from "./Header.module.css";

function useClickOutside(ref, onOutside) {
  useEffect(() => {
    const handler = (e) => ref.current && !ref.current.contains(e.target) && onOutside();
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, [ref, onOutside]);
}

/** Header kiểu GearVN (Figma: Header / GearVN 49:69): thanh đỏ + hàng link phụ. */
export default function Header() {
  const navigate = useNavigate();
  const location = useLocation();
  const [params] = useSearchParams();
  const { user, isStaff, logout } = useAuth();
  const cartCount = useCartCount();
  const [keyword, setKeyword] = useState(params.get("keyword") || "");
  const [menuOpen, setMenuOpen] = useState(false);
  const [userOpen, setUserOpen] = useState(false);
  const menuRef = useRef(null);
  const userRef = useRef(null);
  useClickOutside(menuRef, () => setMenuOpen(false));
  useClickOutside(userRef, () => setUserOpen(false));

  useEffect(() => {
    setMenuOpen(false);
    setUserOpen(false);
  }, [location.pathname]);

  const onSearch = (e) => {
    e.preventDefault();
    const k = keyword.trim();
    navigate(k ? `/products?keyword=${encodeURIComponent(k)}` : "/products");
  };

  return (
    <header className={styles.header}>
      <div className={styles.bar}>
        <div className={styles.inner}>
          <Link to="/" className={styles.logo}>
            <span className={styles.mark}>
              <Icon name="cpu" size={22} />
            </span>
            <span className={styles.brand}>SMART PC</span>
          </Link>

          <div className={styles.menuWrap} ref={menuRef}>
            <button className={styles.chromeBtn} onClick={() => setMenuOpen((o) => !o)} aria-expanded={menuOpen}>
              <Icon name="list" size={18} />
              <span>Danh mục</span>
            </button>
            {menuOpen && (
              <div className={styles.dropdown}>
                <CategoryMenu onNavigate={() => setMenuOpen(false)} />
              </div>
            )}
          </div>

          <form className={styles.search} onSubmit={onSearch} role="search">
            <input
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Bạn cần tìm gì?"
              aria-label="Tìm kiếm sản phẩm"
            />
            <button type="submit" aria-label="Tìm kiếm">
              <Icon name="search" size={18} />
            </button>
          </form>

          <a href="tel:1900" className={styles.action}>
            <Icon name="help" size={22} />
            <span className={styles.actionText}>
              <small>Hotline</small>
              <strong>1900.xxxx</strong>
            </span>
          </a>
          <Link to="/builder" className={styles.action}>
            <Icon name="cpu" size={22} />
            <span className={styles.actionText}>
              <small>Xây dựng</small>
              <strong>Build PC</strong>
            </span>
          </Link>
          <Link to="/account/orders" className={styles.action}>
            <Icon name="truck" size={22} />
            <span className={styles.actionText}>
              <small>Tra cứu</small>
              <strong>đơn hàng</strong>
            </span>
          </Link>
          <Link to="/cart" className={styles.action}>
            <Icon name="cart" size={22} />
            <span className={styles.actionText}>
              <small>Giỏ</small>
              <strong>hàng</strong>
            </span>
            <span className={styles.count}>{cartCount}</span>
          </Link>

          {user ? (
            <div className={styles.menuWrap} ref={userRef}>
              <button className={styles.chromeBtn} onClick={() => setUserOpen((o) => !o)} aria-expanded={userOpen}>
                <Icon name="user" size={18} />
                <span className={styles.userName}>{user.fullName}</span>
                <Icon name="chevronDown" size={14} />
              </button>
              {userOpen && (
                <div className={`${styles.dropdown} ${styles.userMenu}`}>
                  <Link to="/account/profile">Hồ sơ của tôi</Link>
                  <Link to="/account/orders">Đơn hàng</Link>
                  <Link to="/account/builds">Build đã lưu</Link>
                  {isStaff && <Link to="/admin">Trang quản trị</Link>}
                  <button
                    onClick={async () => {
                      await logout();
                      navigate("/");
                    }}
                  >
                    Đăng xuất
                  </button>
                </div>
              )}
            </div>
          ) : (
            <Link to={`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`} className={styles.chromeBtn}>
              <Icon name="user" size={18} />
              <span>Đăng nhập</span>
            </Link>
          )}
        </div>
      </div>

      <nav className={styles.subNav}>
        <div className={styles.inner}>
          <NavLink to="/builder" end className={styles.subLink}>
            <Icon name="cpu" size={16} /> Build PC thủ công
          </NavLink>
          <NavLink to="/builder/ai" className={`${styles.subLink} ${styles.accent}`}>
            <Icon name="sparkle" size={16} /> Build with AI
          </NavLink>
          <NavLink to="/products?sort=price,asc" className={styles.subLink}>
            <Icon name="bolt" size={16} /> Deals hot
          </NavLink>
          <NavLink to="/guides" className={styles.subLink}>
            <Icon name="info" size={16} /> PC Guides
          </NavLink>
          <NavLink to="/warranty" className={styles.subLink}>
            <Icon name="shield" size={16} /> Tra cứu bảo hành
          </NavLink>
          <NavLink to="/shipping-policy" className={styles.subLink}>
            <Icon name="truck" size={16} /> Chính sách giao hàng
          </NavLink>
        </div>
      </nav>
    </header>
  );
}
