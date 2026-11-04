import { useEffect, useState } from 'react';
import { cartService } from './cartService';
import Button from '../../shared/components/Button';
import styles from './Cart.module.css';

export default function Cart() {
  const [cart, setCart] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadCart();
  }, []);

  const loadCart = async () => {
    try {
      const data = await cartService.getCart();
      setCart(data);
    } catch (err) {
      console.error("Failed to load cart", err);
    } finally {
      setLoading(false);
    }
  };

  const updateQty = async (itemId, currentQty, change) => {
    const newQty = currentQty + change;
    if (newQty < 1) return;
    try {
      await cartService.updateQuantity(itemId, newQty);
      loadCart();
    } catch (err) {
      alert(err.message || 'Lỗi cập nhật số lượng');
    }
  };

  const removeItem = async (itemId) => {
    try {
      await cartService.removeItem(itemId);
      loadCart();
    } catch (err) {
      alert(err.message || 'Lỗi xóa sản phẩm');
    }
  };

  if (loading) return <div className={styles.container}>Đang tải giỏ hàng...</div>;
  if (!cart || !cart.items || cart.items.length === 0) {
    return (
      <div className={styles.emptyState}>
        <h2>Giỏ hàng của bạn đang trống</h2>
        <Button variant="primary" to="/builder">Build PC ngay</Button>
      </div>
    );
  }

  return (
    <div className={styles.container}>
      <h2 className={styles.title}>Giỏ hàng của bạn</h2>
      <div className={styles.cartLayout}>
        <div className={styles.itemList}>
          {cart.items.map(item => (
            <div key={item.id} className={styles.cartItem}>
              <div className={styles.itemInfo}>
                <span className={styles.itemName}>{item.productName}</span>
                <span className={styles.itemPrice}>
                  {new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(item.unitPrice)}
                </span>
              </div>
              <div className={styles.itemActions}>
                <div className={styles.qtyControl}>
                  <button onClick={() => updateQty(item.id, item.quantity, -1)}>-</button>
                  <span>{item.quantity}</span>
                  <button onClick={() => updateQty(item.id, item.quantity, 1)}>+</button>
                </div>
                <button className={styles.removeBtn} onClick={() => removeItem(item.id)}>Xóa</button>
              </div>
            </div>
          ))}
        </div>
        <div className={styles.summary}>
          <h3>Tạm tính</h3>
          <div className={styles.totalRow}>
            <span>Tổng tiền:</span>
            <span className={styles.totalPrice}>
              {new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(cart.total)}
            </span>
          </div>
          <Button variant="primary" block to="/checkout">Tiến hành thanh toán</Button>
        </div>
      </div>
    </div>
  );
}