import { useState } from "react";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { formatVnd } from "../../../../utils/format";
import styles from "./OrderSummary.module.css";

/**
 * Khối tổng tiền dùng ở CRT-01 và CHK-01.
 * TODO(backend): chưa có API mã giảm giá — ô nhập hiển thị theo design nhưng luôn báo không hợp lệ.
 */
export default function OrderSummary({ title = "Tóm tắt đơn hàng", itemCount, subtotal, shippingFee = null, discount = 0, showCoupon = false, children, footer }) {
  const [code, setCode] = useState("");
  const [couponError, setCouponError] = useState("");
  const total = subtotal - discount + (shippingFee || 0);
  return (
    <aside className={styles.card}>
      <h2 className="h3">{title}</h2>
      {children}
      {showCoupon && (
        <div className={styles.coupon}>
          <label className="body-sm" htmlFor="coupon">
            Mã giảm giá
          </label>
          <div className={styles.couponRow}>
            <input id="coupon" value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} placeholder="Nhập mã" />
            <Button variant="secondary" onClick={() => setCouponError(code ? "Mã giảm giá không hợp lệ hoặc đã hết hạn." : "Vui lòng nhập mã.")}>
              Áp dụng
            </Button>
          </div>
          {couponError && <p className={styles.error}>{couponError}</p>}
        </div>
      )}
      <dl className={styles.lines}>
        <dt>Tạm tính{itemCount != null ? ` (${itemCount})` : ""}</dt>
        <dd>{formatVnd(subtotal)}</dd>
        <dt>Giảm giá</dt>
        <dd>{discount ? `− ${formatVnd(discount)}` : "0đ"}</dd>
        <dt>Phí giao hàng</dt>
        <dd className={shippingFee == null ? styles.muted : ""}>{shippingFee == null ? "Tính ở bước sau" : shippingFee === 0 ? "Miễn phí" : formatVnd(shippingFee)}</dd>
      </dl>
      <div className={styles.total}>
        <span>Tổng cộng</span>
        <strong>{formatVnd(total)}</strong>
      </div>
      {footer}
    </aside>
  );
}

export function SecureNote({ children }) {
  return (
    <p className={styles.note}>
      <Icon name="shield" size={14} /> {children}
    </p>
  );
}
