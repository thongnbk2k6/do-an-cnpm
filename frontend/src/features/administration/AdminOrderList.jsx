import { useEffect, useState } from 'react';
import { orderService } from '../orders/orderService';
import Button from '../../shared/components/Button';
import Badge from '../../shared/components/Badge';
import styles from './AdminOrderList.module.css';

export default function AdminOrderList() {
  const [orders, setOrders] = useState([]);

  useEffect(() => {
    loadOrders();
  }, []);

  const loadOrders = async () => {
    try {
      const res = await orderService.getAdminOrders();
      setOrders(Array.isArray(res) ? res : res.content || []);
    } catch (err) {
      console.error("Failed to load admin orders", err);
    }
  };

  const updateStatus = async (orderId, newStatus) => {
    try {
      await orderService.updateOrderStatus(orderId, newStatus);
      loadOrders();
    } catch (err) {
      alert(err.message || 'Status transition failed');
    }
  };

  return (
    <div className={styles.adminOrdersContainer}>
      <h2 className={styles.pageTitle}>Order Fulfillment Management</h2>
      <div className={styles.tableWrapper}>
        <table className={styles.orderTable}>
          <thead>
            <tr>
              <th>Order Number</th>
              <th>Customer ID</th>
              <th>Status</th>
              <th>Total</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {orders.map(order => (
              <tr key={order.id}>
                <td className={styles.boldText}>{order.orderNumber}</td>
                <td className={styles.monoText}>{order.customerId?.split('-')[0]}...</td>
                <td>
                  <Badge>{order.status}</Badge>
                </td>
                <td className={styles.boldText}>
                  {new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(order.total)}
                </td>
                <td className={styles.actionCell}>
                  {order.status === 'CONFIRMED' && (
                    <Button variant="secondary" onClick={() => updateStatus(order.id, 'PROCESSING')}>Process</Button>
                  )}
                  {order.status === 'PROCESSING' && (
                    <Button variant="secondary" onClick={() => updateStatus(order.id, 'SHIPPED')}>Ship</Button>
                  )}
                  {order.status === 'SHIPPED' && (
                    <Button variant="primary" onClick={() => updateStatus(order.id, 'DELIVERED')}>Deliver</Button>
                  )}
                </td>
              </tr>
            ))}
            {orders.length === 0 && (
              <tr><td colSpan="5" className={styles.emptyState}>No orders found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}