import { useEffect } from "react";
import { Link } from "react-router-dom";
import Icon from "../../../components/ui/Icon/Icon";
import { useCountdown, useCurrentFlashSale, useRefreshPricesWhenSaleEnds, splitDuration } from "../hooks/useFlashSale";
import { saleThemeStyle, soldPercent } from "../pricing";
import styles from "./FlashSale.module.css";

/** Đồng hồ đếm ngược tới endsAt: "1 ngày 02:03:04". Hết giờ thì tải lại giá. */
export function Countdown({ endsAt, className = "" }) {
  const refresh = useRefreshPricesWhenSaleEnds();
  const left = useCountdown(endsAt, refresh);
  const { days, parts } = splitDuration(left);
  return (
    <span className={`${styles.countdown} ${className}`} aria-label="Thời gian còn lại">
      {days > 0 && <span className={styles.days}>{days} ngày</span>}
      {parts.map((p, i) => (
        <span key={i} className={styles.unit}>
          <b>{p}</b>
          {i < 2 && <i>:</i>}
        </span>
      ))}
    </span>
  );
}

/**
 * Thanh mảnh trên cùng trang khi có chiến dịch: nhãn, đếm ngược, link tới khung flash sale ở trang chủ.
 * Đồng thời đặt --sale-accent lên <html> để thẻ sản phẩm, trang chi tiết, giỏ hàng dùng chung màu chiến dịch;
 * hết chiến dịch thì gỡ ra, giao diện về màu bình thường.
 */
export function FlashSaleStrip() {
  const { data: sale } = useCurrentFlashSale();
  const color = sale?.themeColor;
  useEffect(() => {
    const root = document.documentElement;
    if (color) root.style.setProperty("--sale-accent", color);
    else root.style.removeProperty("--sale-accent");
    return () => root.style.removeProperty("--sale-accent");
  }, [color]);
  if (!sale) return null;
  return <FlashSaleStripView sale={sale} />;
}

export function FlashSaleStripView({ sale }) {
  return (
    <div className={styles.strip} style={saleThemeStyle(sale)}>
      <div className={styles.stripInner}>
        <Icon name="bolt" size={16} />
        <strong>{sale.badgeText || "FLASH SALE"}</strong>
        <span className={styles.stripText}>{sale.name}</span>
        <span className={styles.stripSep}>·</span>
        <span>Kết thúc sau</span>
        <Countdown endsAt={sale.endsAt} className={styles.stripCountdown} />
        <Link to="/#flash-sale" className={styles.stripLink}>
          Xem ngay <Icon name="chevronRight" size={14} />
        </Link>
      </div>
    </div>
  );
}

/** Banner lớn của chiến dịch ở đầu trang chủ (tiêu đề, mô tả, ảnh do admin thiết lập). */
export function FlashSaleBanner({ sale }) {
  return (
    <a href="#flash-sale" className={styles.banner} style={saleThemeStyle(sale)}>
      {sale.bannerImageUrl && (
        <img
          key={sale.bannerImageUrl}
          src={sale.bannerImageUrl}
          alt=""
          className={styles.bannerImg}
          onError={(e) => {
            e.currentTarget.style.display = "none";
          }}
        />
      )}
      <div className={styles.bannerBody}>
        <span className={styles.bannerBadge}>
          <Icon name="bolt" size={14} /> {sale.badgeText || "FLASH SALE"}
        </span>
        <h2 className={styles.bannerTitle}>{sale.bannerTitle || sale.name}</h2>
        {sale.bannerSubtitle && <p className={styles.bannerSubtitle}>{sale.bannerSubtitle}</p>}
        <div className={styles.bannerFoot}>
          <span>Kết thúc sau</span>
          <Countdown endsAt={sale.endsAt} />
          <span className={styles.bannerCta}>
            Săn sale ngay <Icon name="chevronRight" size={14} />
          </span>
        </div>
      </div>
    </a>
  );
}

/** Thanh "Đã bán x/y" dưới giá. */
export function SoldBar({ flashSale, compact = false }) {
  const soldOut = flashSale.remaining <= 0;
  return (
    <div className={`${styles.soldBar} ${compact ? styles.soldBarCompact : ""}`} title={`Đã bán ${flashSale.sold}/${flashSale.quota}`}>
      <span className={styles.soldFill} style={{ width: `${Math.max(soldPercent(flashSale), 8)}%` }} />
      <span className={styles.soldText}>{soldOut ? "Đã hết suất" : `Đã bán ${flashSale.sold}/${flashSale.quota}`}</span>
    </div>
  );
}

/** Khung flash sale ở trang chi tiết: nhãn, đếm ngược, số suất còn lại, giới hạn mỗi khách. */
export function SaleBox({ flashSale }) {
  const soldOut = flashSale.remaining <= 0;
  return (
    <div className={styles.box}>
      <div className={styles.boxHead}>
        <span className={styles.boxBadge}>
          <Icon name="bolt" size={14} /> {flashSale.badgeText || "FLASH SALE"}
        </span>
        <span className={styles.boxEnds}>
          Kết thúc sau <Countdown endsAt={flashSale.endsAt} />
        </span>
      </div>
      <SoldBar flashSale={flashSale} />
      <p className={styles.boxNote}>
        {soldOut
          ? "Đã hết suất giá sale – sản phẩm đang bán giá thường."
          : `Còn ${flashSale.remaining} suất · Tối đa ${flashSale.perCustomerLimit} sản phẩm/khách ở giá sale.`}
      </p>
    </div>
  );
}

/** Nhãn nhỏ "⚡ FLASH SALE" gắn trên ảnh sản phẩm. */
export function SaleTag({ label }) {
  return (
    <span className={styles.tag}>
      <Icon name="bolt" size={12} /> {label || "FLASH SALE"}
    </span>
  );
}
