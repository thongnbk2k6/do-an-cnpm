import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { Chip, SectionHeader, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import CategoryMenu from "../../../../components/layout/CategoryMenu/CategoryMenu";
import { ProductGrid } from "../../components/ProductCard/ProductCard";
import { useProducts } from "../../hooks/useCatalog";
import { CATEGORY_META, EXTRA_MENU, GEAR_CATEGORIES, GEAR_QUERY } from "../../../../utils/constants";
import styles from "./HomePage.module.css";

const SLIDES = ["Slider: Build PC – tặng màn 240Hz", "Build with AI – cấu hình chuẩn trong 30 giây", "Trả góp 0% cho linh kiện cao cấp"];
const SIDE_BANNERS = ["Sinh viên giảm thêm 1%", "Trả góp 0%", "Tra cứu bảo hành"];
const SUB_BANNERS = ["Linh kiện giảm đến 30%", "Build with AI – thử ngay"];
const PROMO_STRIP = [
  { label: "Combo CPU + Main", to: "/products?category=CPU" },
  { label: "Tuần lễ VGA", to: "/products?category=GPU" },
  { label: "Gear giá sốc", to: `/products?category=${GEAR_QUERY}` },
  { label: "PC lắp sẵn", to: "/prebuilt" },
];
const NEWS = ["Chọn nguồn bao nhiêu W là đủ?", "DDR4 hay DDR5 khi build PC 2026?", "Cấu hình gaming 25 triệu tối ưu", "Lắp PC lần đầu: 10 lỗi hay gặp"];
const COMPONENT_TABS = ["CPU", "MAINBOARD", "GPU", "RAM"];

function Countdown() {
  const [left, setLeft] = useState(2 * 3600 + 15 * 60 + 47);
  useEffect(() => {
    const t = setInterval(() => setLeft((s) => (s > 0 ? s - 1 : 0)), 1000);
    return () => clearInterval(t);
  }, []);
  const parts = [Math.floor(left / 3600), Math.floor((left % 3600) / 60), left % 60].map((n) => String(n).padStart(2, "0"));
  return (
    <span className={styles.countdown}>
      {parts.map((p, i) => (
        <span key={i}>
          <b>{p}</b>
          {i < 2 && ":"}
        </span>
      ))}
    </span>
  );
}

/** CUS-01 Trang chủ */
export default function HomePage() {
  const navigate = useNavigate();
  const [slide, setSlide] = useState(0);
  const [aiPrompt, setAiPrompt] = useState("");
  const [componentTab, setComponentTab] = useState("CPU");

  const deals = useProducts({ sort: "price,asc", size: 5, inStock: true });
  const featured = useProducts({ sort: "price,desc", size: 5 });
  const components = useProducts({ category: componentTab, size: 5 });

  useEffect(() => {
    const t = setInterval(() => setSlide((s) => (s + 1) % SLIDES.length), 5000);
    return () => clearInterval(t);
  }, []);

  return (
    <div className={styles.page}>
      {/* Hero */}
      <section className={styles.hero}>
        <CategoryMenu className={styles.menu} />
        <div className={styles.heroMain}>
          <Link to="/builder" className={`${styles.banner} ${styles.slider}`}>
            <span>{SLIDES[slide]}</span>
            <span className={styles.dots}>
              {SLIDES.map((_, i) => (
                <span key={i} className={i === slide ? styles.dotActive : ""} />
              ))}
            </span>
          </Link>
          <div className={styles.subBanners}>
            {SUB_BANNERS.map((b, i) => (
              <Link key={b} to={i === 1 ? "/builder/ai" : "/products"} className={styles.banner}>
                {b}
              </Link>
            ))}
          </div>
        </div>
        <div className={styles.side}>
          {SIDE_BANNERS.map((b) => (
            <div key={b} className={styles.banner}>
              {b}
            </div>
          ))}
        </div>
      </section>

      <section className={styles.strip}>
        {PROMO_STRIP.map((b) => (
          <Link key={b.label} to={b.to} className={styles.banner}>
            {b.label}
          </Link>
        ))}
      </section>

      {/* AI entry */}
      <section className={styles.aiBox}>
        <span className={styles.aiIcon}>
          <Icon name="sparkle" size={24} />
        </span>
        <div className={styles.aiText}>
          <h2 className="h3">Build PC với AI</h2>
          <p className="body-sm text-secondary">Mô tả nhu cầu – AI đề xuất cấu hình từ hàng đang có và kiểm tra tương thích.</p>
        </div>
        <form
          className={styles.aiForm}
          onSubmit={(e) => {
            e.preventDefault();
            navigate(`/builder/ai${aiPrompt ? `?prompt=${encodeURIComponent(aiPrompt)}` : ""}`);
          }}
        >
          <input
            value={aiPrompt}
            onChange={(e) => setAiPrompt(e.target.value)}
            placeholder="VD: PC gaming 1440p khoảng 25 triệu..."
            aria-label="Mô tả nhu cầu"
          />
          <Button type="submit">Build with AI</Button>
          <Button variant="secondary" to="/builder">
            Tự build thủ công
          </Button>
        </form>
      </section>

      {/* Flash sale */}
      <section className={styles.flash}>
        <div className={styles.flashHead}>
          <Icon name="bolt" size={24} />
          <h2 className={styles.flashTitle}>FLASH SALE</h2>
          <Countdown />
          <Link to="/products?sort=price,asc" className={styles.flashMore}>
            Xem tất cả <Icon name="chevronRight" size={14} />
          </Link>
        </div>
        {deals.isLoading ? <PageLoader /> : <ProductGrid products={deals.data?.items || []} />}
      </section>

      {/* Featured */}
      <section className={styles.block}>
        <SectionHeader title="Sản phẩm nổi bật" action="Xem tất cả" actionTo="/products?sort=price,desc" />
        {featured.isLoading ? <PageLoader /> : <ProductGrid products={featured.data?.items || []} />}
      </section>

      {/* Components by category */}
      <section className={styles.block}>
        <SectionHeader title="Linh kiện máy tính" action="Xem tất cả" actionTo={`/products?category=${componentTab}`}>
          <div className={styles.tabs}>
            {COMPONENT_TABS.map((c) => (
              <Chip key={c} active={c === componentTab} onClick={() => setComponentTab(c)}>
                {CATEGORY_META[c].short}
              </Chip>
            ))}
          </div>
        </SectionHeader>
        {components.isLoading ? <PageLoader /> : <ProductGrid products={components.data?.items || []} />}
      </section>

      {/* Category icons */}
      <section className={styles.block}>
        <SectionHeader title="Danh mục sản phẩm" action="Xem tất cả" actionTo="/products" />
        <div className={styles.catGrid}>
          {Object.entries(CATEGORY_META).filter(([code]) => !GEAR_CATEGORIES.includes(code)).map(([code, m]) => (
            <Link key={code} to={`/products?category=${code}`} className={styles.catItem}>
              <Icon name={m.icon} size={28} />
              <span>{m.short}</span>
            </Link>
          ))}
          {EXTRA_MENU.map((m) => (
            <Link key={m.code} to={m.to} className={styles.catItem}>
              <Icon name={m.icon} size={28} />
              <span>{m.short}</span>
            </Link>
          ))}
        </div>
      </section>

      {/* News */}
      <section className={styles.block}>
        <SectionHeader title="Tin tức & hướng dẫn build PC" action="Xem tất cả" actionTo="/guides" />
        <div className={styles.news}>
          {NEWS.map((n) => (
            <Link key={n} to="/guides" className={styles.newsItem}>
              <ProductImage height={140} />
              <p>{n}</p>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}
