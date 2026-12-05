import { useEffect, useState } from "react";
import Button from "../../../components/ui/Button/Button";
import { trackingStore } from "../trackingStore";
import styles from "./ConsentBanner.module.css";

/** Banner xin đồng ý tracking. Chỉ hiện khi khách chưa chọn; lựa chọn lưu trong localStorage. */
export default function ConsentBanner() {
  const [consent, setConsent] = useState(trackingStore.getConsent());

  useEffect(() => trackingStore.subscribe(setConsent), []);

  if (consent) return null;

  return (
    <div className={styles.banner} role="region" aria-label="Đồng ý ghi nhận hành vi">
      <div className={styles.inner}>
        <p className={styles.text}>
          Chúng tôi ghi nhận các sản phẩm bạn xem để gợi ý và báo giá phù hợp hơn. Dữ liệu không dùng để nhận diện bạn
          khi chưa đăng nhập.
        </p>
        <div className={styles.actions}>
          <Button variant="secondary" size="sm" onClick={() => trackingStore.decline()}>
            Từ chối
          </Button>
          <Button size="sm" onClick={() => trackingStore.accept()}>
            Đồng ý
          </Button>
        </div>
      </div>
    </div>
  );
}
