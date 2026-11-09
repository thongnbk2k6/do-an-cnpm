import { Link } from "react-router-dom";
import styles from "./Footer.module.css";

const COLUMNS = [
  { title: "Về Smart PC", links: [["Giới thiệu", "/about"], ["Tuyển dụng", "/careers"], ["Liên hệ", "/contact"]] },
  {
    title: "Chính sách",
    links: [["Bảo hành", "/warranty"], ["Giao hàng", "/shipping-policy"], ["Đổi trả", "/returns"], ["Bảo mật", "/privacy"], ["Thanh toán", "/payment"]],
  },
  {
    title: "Thông tin",
    links: [["Hệ thống cửa hàng", "/stores"], ["Hướng dẫn build PC", "/guides"], ["Tra cứu đơn hàng", "/account/orders"], ["Build with AI", "/builder/ai"]],
  },
];

/** Footer (Figma: Footer / GearVN 49:156) */
export default function Footer() {
  return (
    <footer className={styles.footer}>
      <div className={styles.inner}>
        <div className={styles.columns}>
          {COLUMNS.map((col) => (
            <div key={col.title} className={styles.col}>
              <p className={styles.title}>{col.title}</p>
              {col.links.map(([label, to]) => (
                <Link key={label} to={to} className={styles.link}>
                  {label}
                </Link>
              ))}
            </div>
          ))}
          <div className={styles.col}>
            <p className={styles.title}>Tổng đài hỗ trợ (8:00–21:00)</p>
            <p className={styles.line}>
              Mua hàng: <strong>1900.xxxx</strong>
            </p>
            <p className={styles.line}>
              Bảo hành: <strong>1900.yyyy</strong>
            </p>
            <p className={styles.line}>
              Khiếu nại: <strong>1800.zzzz</strong>
            </p>
            <p className={styles.line}>
              Email: <strong>cskh@smartpc.vn</strong>
            </p>
          </div>
          <div className={styles.col}>
            <p className={styles.title}>Đơn vị vận chuyển</p>
            <div className={styles.logos}>
              {[0, 1, 2, 3].map((i) => (
                <span key={i} className={styles.logo} />
              ))}
            </div>
            <p className={styles.title}>Cách thức thanh toán</p>
            <div className={styles.logos}>
              {[0, 1, 2, 3].map((i) => (
                <span key={i} className={styles.logo} />
              ))}
            </div>
          </div>
        </div>
        <div className={styles.bottom}>
          <div className={styles.social}>
            <p className={styles.title}>Kết nối với chúng tôi</p>
            {[0, 1, 2, 3].map((i) => (
              <span key={i} className={styles.dot} />
            ))}
          </div>
          <p className="caption text-tertiary">© 2026 Smart PC Builder · Đồ án CNPM HCMUT</p>
        </div>
      </div>
    </footer>
  );
}
