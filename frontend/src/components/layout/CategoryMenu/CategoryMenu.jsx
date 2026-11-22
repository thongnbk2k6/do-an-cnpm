import { Link } from "react-router-dom";
import Icon from "../../ui/Icon/Icon";
import { useCategories } from "../../../features/catalog/hooks/useCatalog";
import { CATEGORY_META, EXTRA_MENU, GEAR_CATEGORIES } from "../../../utils/constants";
import styles from "./CategoryMenu.module.css";

/** Menu danh mục dọc (Figma: Category Menu / GearVN) — dùng ở trang chủ và dropdown "Danh mục". */
export default function CategoryMenu({ onNavigate, className = "" }) {
  const { data: categories = [] } = useCategories();
  const items = [
    // Bàn phím / chuột / tai nghe gộp vào mục "Gear" phía dưới.
    ...categories.filter((c) => !GEAR_CATEGORIES.includes(c.code)).map((c) => ({
      to: `/products?category=${c.code}`,
      label: c.name,
      icon: CATEGORY_META[c.code]?.icon || "grid",
    })),
    ...EXTRA_MENU.map((e) => ({ to: e.to, label: e.label, icon: e.icon })),
  ];
  return (
    <nav className={`${styles.menu} ${className}`} aria-label="Danh mục sản phẩm">
      {items.map((it) => (
        <Link key={it.label} to={it.to} className={styles.item} onClick={onNavigate}>
          <Icon name={it.icon} size={18} />
          <span className={styles.label}>{it.label}</span>
          <Icon name="chevronRight" size={14} className={styles.chevron} />
        </Link>
      ))}
    </nav>
  );
}
