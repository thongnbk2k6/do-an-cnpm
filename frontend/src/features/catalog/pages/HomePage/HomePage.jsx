import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { Chip, SectionHeader, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import CategoryMenu from "../../../../components/layout/CategoryMenu/CategoryMenu";
import { ProductGrid } from "../../components/ProductCard/ProductCard";
import { useProducts } from "../../hooks/useCatalog";
import { CATEGORY_META, EXTRA_MENU, GEAR_CATEGORIES, GEAR_QUERY } from "../../../../utils/constants";
import { useCurrentFlashSale } from "../../../flashsale/hooks/useFlashSale";
import { Countdown, FlashSaleBanner } from "../../../flashsale/components/FlashSale";
import { saleThemeStyle } from "../../../flashsale/pricing";
import styles from "./HomePage.module.css";

const SLIDES = [
  { label: "Build PC – tặng màn 240Hz", to: "/builder", image: "/images/home/hero-build-pc.webp" },
  { label: "Build with AI – cấu hình chuẩn trong 30 giây", to: "/builder/ai", image: "/images/home/hero-ai-builder.webp" },
  { label: "Trả góp 0% cho linh kiện cao cấp", to: "/products", image: "/images/home/hero-installment.webp" },
];

const SIDE_BANNERS = [
  { label: "Sinh viên giảm thêm 1%", image: "/images/home/side-student.webp" },
  { label: "Trả góp 0%", image: "/images/home/side-finance.webp" },
  { label: "Tra cứu bảo hành", image: "/images/home/side-warranty.webp" },
];

const SUB_BANNERS = [
  { label: "Linh kiện giảm đến 30%", to: "/products", image: "/images/home/sub-components.webp" },
  { label: "Build with AI – thử ngay", to: "/builder/ai", image: "/images/home/sub-ai-try.webp" },
];

const PROMO_STRIP = [
  { label: "Combo CPU + Main", to: "/products?category=CPU", image: "/images/home/promo-cpu-main.webp" },
  { label: "Tuần lễ VGA", to: "/products?category=GPU", image: "/images/home/promo-vga.webp" },
  { label: "Gear giá sốc", to: `/products?category=${GEAR_QUERY}`, image: "/images/home/promo-gear.webp" },
  { label: "PC lắp sẵn", to: "/prebuilt", image: "/images/home/promo-prebuilt.webp" },
];

const NEWS = [
  { title: "Chọn nguồn bao nhiêu W là đủ?", image: "/images/home/news-psu.webp" },
  { title: "DDR4 hay DDR5 khi build PC 2026?", image: "/images/home/news-ram.webp" },
  { title: "Cấu hình gaming 25 triệu tối ưu", image: "/images/home/news-build-25m.webp" },
  { title: "Lắp PC lần đầu: 10 lỗi hay gặp", image: "/images/home/news-pc-guide.webp" },
];

const COMPONENT_TABS = ["CPU", "MAINBOARD", "GPU", "RAM"];

function BannerImage({ src, alt }) {
  return (
    <img
      key={src}
      src={src}
      alt={alt}
      className={styles.bannerImg}
      onError={(e) => {
        e.currentTarget.style.display = "none";
      }}
    />
  );
}

/** CUS-01 Trang chủ */
export default function HomePage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [slide, setSlide] = useState(0);
  const [aiPrompt, setAiPrompt] = useState("");
  const [componentTab, setComponentTab] = useState("CPU");

  // Flash sale: chiến dịch đang diễn ra do admin thiết lập (null -> ẩn banner và khung flash sale).
  const { data: flashSale } = useCurrentFlashSale();
  const featured = useProducts({ sort: "price,desc", size: 5 });
  const components = useProducts({ category: componentTab, size: 5 });

  useEffect(() => {
    const t = setInterval(() => setSlide((s) => (s + 1) % SLIDES.length), 5000);
    return () => clearInterval(t);
  }, []);

  // Link "/#flash-sale" từ thanh flash sale ở header: cuộn tới khung flash sale khi đã có dữ liệu.
  useEffect(() => {
    if (location.hash === "#flash-sale" && flashSale) {
      document.getElementById("flash-sale")?.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  }, [location.hash, flashSale]);

  return (
    <div className={styles.page}>
      {flashSale && <FlashSaleBanner sale={flashSale} />}

      {/* Hero */}
      <section className={styles.hero}>
        <CategoryMenu className={styles.menu} />
        <div className={styles.heroMain}>
          <Link to={SLIDES[slide].to} className={`${styles.banner} ${styles.slider}`}>
            <BannerImage src={SLIDES[slide].image} alt={SLIDES[slide].label} />
            <span className={styles.bannerLabel}>{SLIDES[slide].label}</span>
            <span className={styles.dots}>
              {SLIDES.map((_, i) => (
                <span key={i} className={i === slide ? styles.dotActive : ""} />
              ))}
            </span>
          </Link>
          <div className={styles.subBanners}>
            {SUB_BANNERS.map((b) => (
              <Link key={b.label} to={b.to} className={styles.banner}>
                <BannerImage src={b.image} alt={b.label} />
                <span className={styles.bannerLabel}>{b.label}</span>
              </Link>
            ))}
          </div>
        </div>
        <div className={styles.side}>
          {SIDE_BANNERS.map((b) => (
            <div key={b.label} className={styles.banner}>
              <BannerImage src={b.image} alt={b.label} />
              <span className={styles.bannerLabel}>{b.label}</span>
            </div>
          ))}
        </div>
      </section>

      <section className={styles.strip}>
        {PROMO_STRIP.map((b) => (
          <Link key={b.label} to={b.to} className={styles.banner}>
            <BannerImage src={b.image} alt={b.label} />
            <span className={styles.bannerLabel}>{b.label}</span>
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

      {/* Flash sale: chỉ hiện khi có chiến dịch đang diễn ra */}
      {flashSale && flashSale.products.length > 0 && (
        <section id="flash-sale" className={styles.flash} style={saleThemeStyle(flashSale)}>
          <div className={styles.flashHead}>
            <Icon name="bolt" size={24} />
            <h2 className={styles.flashTitle}>{flashSale.badgeText || "FLASH SALE"}</h2>
            <span className={styles.flashEnds}>Kết thúc sau</span>
            <Countdown endsAt={flashSale.endsAt} />
            <span className={styles.flashName}>{flashSale.name}</span>
          </div>
          <ProductGrid products={flashSale.products} />
        </section>
      )}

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
            <Link key={n.title} to="/guides" className={styles.newsItem}>
              <ProductImage src={n.image} alt={n.title} height={140} className={styles.newsThumb} />
              <p>{n.title}</p>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}