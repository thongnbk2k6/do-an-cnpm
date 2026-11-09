import { Suspense } from "react";
import { Link, Outlet } from "react-router-dom";
import Icon from "../../../components/ui/Icon/Icon";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import styles from "./Checkout.module.css";

/** Header tối giản cho luồng thanh toán (CHK-01): chỉ logo + "Thanh toán an toàn", không footer. */
export default function CheckoutLayout() {
  return (
    <div className={styles.shell}>
      <header className={styles.bar}>
        <div className={styles.barInner}>
          <Link to="/" className={styles.logo}>
            <span className={styles.mark}>
              <Icon name="cpu" size={20} />
            </span>
            SMART PC
          </Link>
          <span className={styles.secure}>
            <Icon name="lock" size={16} /> Thanh toán an toàn
          </span>
        </div>
      </header>
      <Suspense fallback={<PageLoader />}>
        <Outlet />
      </Suspense>
    </div>
  );
}
