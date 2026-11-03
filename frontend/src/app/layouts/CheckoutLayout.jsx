import { Link, Outlet } from 'react-router-dom';
import logoCpu from '../../assets/icons/checkout-logo-cpu.svg';
import lockIcon from '../../assets/icons/checkout-lock.svg';
import styles from './CheckoutLayout.module.css';

/** Figma "Checkout Header": header rút gọn, không có menu, để khách tập trung thanh toán. */
export default function CheckoutLayout() {
  return (
    <div className={styles.shell}>
      <header className={styles.header}>
        <div className={`container ${styles.headerInner}`}>
          <Link to="/" className={styles.logo}>
            <span className={styles.logoMark}><img src={logoCpu} alt="" width="20" height="20" /></span>
            <span className="text-h3">SMART PC</span>
          </Link>
          <span className={styles.secure}>
            <img src={lockIcon} alt="" width="16" height="16" />
            Thanh toán an toàn
          </span>
        </div>
      </header>
      <main className={styles.main}><Outlet /></main>
    </div>
  );
}
