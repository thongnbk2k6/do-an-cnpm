import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { orderService } from './orderService';
import Badge from '../../shared/components/Badge';
import styles from './OrderDetail.module.css';

export default function OrderDetail() {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchOrder = async () => {
      try {
        const data = await orderService.getOrderDetail(orderId);
        setOrder(data);
      } catch (err) {
        console.error("Lỗi tải đơn hàng", err);
      } finally {
        setLoading(false);
      }
    };
    fetchOrder();
  }, [orderId]);

  if (loading) return <div className={styles.container}>Đang tải thông tin...</div>;
  if (!order) return <div className={styles.container}>Không tìm thấy đơn hàng.</div>;

  return (
    <div className={styles.container}>
      <div className={styles.header}>
        <Link to="/account/orders" className={styles.backLink}>&larr; Quay lại danh sách</Link>
        <div className={styles.titleRow}>
          <h2>Đơn hàng #{order.orderNumber}</h2>
          <Badge>{order.status}</Badge>
        </div>
      </div>

      <div className={styles.grid}>
        <div className={styles.card}>
          <h3>Thông tin giao hàng</h3>
          <p><strong>Người nhận:</strong> {order.shippingAddress?.recipientName}</p>
          <p><strong>Điện thoại:</strong> {order.shippingAddress?.phone}</p>
          <p><strong>Địa chỉ:</strong> {order.shippingAddress?.street}, {order.shippingAddress?.ward}, {order.shippingAddress?.province}</p>
        </div>
        <div className={styles.card}>
          <h3>Thanh toán</h3>
          <p><strong>Phương thức:</strong> {order.paymentMethod}</p>
          <p><strong>Tổng tiền:</strong> <span className={styles.highlight}>{new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(order.total)}</span></p>
        </div>
      </div>

      <div className={styles.itemsCard}>
        <h3>Sản phẩm đã đặt</h3>
        {order.items?.map(item => (
          <div key={item.productId} className={styles.itemRow}>
            <span>{item.productName} (x{item.quantity})</span>
            <span>{new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(item.price)}</span>
          </div>
        ))}
      </div>
    </div>
  );
}