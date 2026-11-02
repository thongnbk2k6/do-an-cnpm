import { Outlet } from 'react-router-dom';
import SiteHeader from './SiteHeader.jsx';
import SiteFooter from './SiteFooter.jsx';
import styles from './CustomerLayout.module.css';

/** Trang khách hàng: header đỏ + nội dung + footer. Nền trang do từng page tự đặt. */
export default function CustomerLayout() {
  return (
    <div className={styles.shell}>
      <SiteHeader />
      <main className={styles.main}><Outlet /></main>
      <SiteFooter />
    </div>
  );
}
