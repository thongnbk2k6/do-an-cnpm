import styles from './SiteFooter.module.css';

const LINK_COLUMNS = [
  { title: 'Về Smart PC', links: ['Giới thiệu', 'Tuyển dụng', 'Liên hệ'] },
  { title: 'Chính sách', links: ['Bảo hành', 'Giao hàng', 'Đổi trả', 'Bảo mật', 'Thanh toán'] },
  { title: 'Thông tin', links: ['Hệ thống cửa hàng', 'Hướng dẫn build PC', 'Tra cứu đơn hàng', 'Build with AI'] },
];

const HOTLINES = [
  ['Mua hàng:', '1900.xxxx'],
  ['Bảo hành:', '1900.yyyy'],
  ['Khiếu nại:', '1800.zzzz'],
  ['Email:', 'cskh@smartpc.vn'],
];

/** Figma "Footer / GearVN". Ô xám là chỗ đặt logo đối tác/mạng xã hội (Figma để placeholder). */
export default function SiteFooter() {
  return (
    <footer className={styles.footer}>
      <div className="container">
        <div className={styles.columns}>
          {LINK_COLUMNS.map((column) => (
            <div key={column.title} className={styles.column}>
              <p className="text-label-strong">{column.title}</p>
              {column.links.map((link) => <p key={link} className="text-secondary">{link}</p>)}
            </div>
          ))}
          <div className={styles.column}>
            <p className="text-label-strong">Tổng đài hỗ trợ (8:00–21:00)</p>
            {HOTLINES.map(([label, value]) => (
              <p key={label} className={styles.hotline}>
                <span className="text-secondary">{label}</span>
                <span className={styles.hotlineValue}>{value}</span>
              </p>
            ))}
          </div>
          <div className={styles.column}>
            <p className="text-label-strong">Đơn vị vận chuyển</p>
            <div className={styles.logos}>{[1, 2, 3, 4].map((n) => <span key={n} className={styles.logoSlot} />)}</div>
            <p className="text-label-strong">Cách thức thanh toán</p>
            <div className={styles.logos}>{[1, 2, 3, 4].map((n) => <span key={n} className={styles.logoSlot} />)}</div>
          </div>
        </div>
        <div className={styles.bottom}>
          <div className={styles.social}>
            <p className="text-label-strong">Kết nối với chúng tôi</p>
            {[1, 2, 3, 4].map((n) => <span key={n} className={styles.socialSlot} />)}
          </div>
          <p className="text-caption text-tertiary">© 2026 Smart PC Builder · Đồ án CNPM HCMUT</p>
        </div>
      </div>
    </footer>
  );
}
