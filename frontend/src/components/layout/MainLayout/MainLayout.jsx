import { Suspense, useEffect } from "react";
import { Outlet, useLocation } from "react-router-dom";
import Header from "../Header/Header";
import Footer from "../Footer/Footer";
import { PageLoader } from "../../ui/Spinner/Spinner";
import ConsentBanner from "../../../features/crm/components/ConsentBanner";
import { FlashSaleStrip } from "../../../features/flashsale/components/FlashSale";
import styles from "./MainLayout.module.css";

/** Layout trang khách hàng: Header + nội dung + Footer. */
export default function MainLayout() {
  const { pathname } = useLocation();
  // Không được return kết quả của scrollTo: Chrome/Edge mới trả về Promise, React sẽ gọi nó như hàm cleanup và crash.
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  return (
    <div className={styles.shell}>
      <FlashSaleStrip />
      <Header />
      <main className={styles.main}>
        <Suspense fallback={<PageLoader />}>
          <Outlet />
        </Suspense>
      </main>
      <Footer />
      <ConsentBanner />
    </div>
  );
}

/** Wrapper nội dung trang có container + khoảng cách chuẩn. */
export function Page({ children, className = "", narrow = false }) {
  return <div className={`${styles.page} ${narrow ? styles.narrow : ""} ${className}`}>{children}</div>;
}
