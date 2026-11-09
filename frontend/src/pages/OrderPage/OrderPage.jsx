import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { vnd } from '../../utils/vnd';
const labels = { CONFIRMED: 'Đã xác nhận', PROCESSING: 'Đang xử lý', ON_HOLD: 'Tạm giữ', CANCEL_REQUESTED: 'Chờ duyệt hủy', CANCELLED: 'Đã hủy' };
export default function OrderPage() {
  const { auth, request } = useAuth();
  const [orders, setOrders] = useState(null), [message, setMessage] = useState(''), [page, setPage] = useState(0);
  const load = useCallback(async () => { if (!auth) return; try { setOrders(await request(`/orders?page=${page}&size=10`)); } catch (e) { setMessage(e.message); } }, [auth, request, page]);
  useEffect(() => { load(); }, [load]);
  const cancel = async id => { try { await request(`/orders/${id}/cancellations`, { method: 'POST' }); setMessage('Đã gửi yêu cầu hủy. Nhân viên sẽ xem xét.'); await load(); } catch (e) { setMessage(e.message); } };
  if (!auth) return <main className="container pc-page"><h2>Đơn hàng</h2><p>Vui lòng <Link to="/auth?action=login">đăng nhập</Link> để xem đơn hàng.</p></main>;
  return <main className="container pc-page"><h2>Đơn hàng của bạn</h2>{message && <p role="status" className="pc-notice">{message}</p>}{!orders ? <p>Đang tải...</p> : !orders.items.length ? <p>Chưa có đơn hàng.</p> : <><div className="pc-orders">{orders.items.map(order => <article key={order.orderId} className="pc-order"><div className="pc-order-head"><strong>Đơn hàng {order.orderId.slice(0,8)}</strong><span>{labels[order.status] || order.status}</span></div><p>{new Date(order.createdAt).toLocaleString('vi-VN')} · {order.paymentMethod}</p><ul>{order.items.map((item, i) => <li key={`${item.productId}-${i}`}>{item.productName} × {item.quantity} — {vnd(item.unitPrice)}</li>)}</ul><p>Giao đến: {order.shippingAddress.recipientName}, {order.shippingAddress.street}, {order.shippingAddress.ward}, {order.shippingAddress.province}</p><strong>Tổng: {vnd(order.total)}</strong>{['CONFIRMED','PROCESSING','ON_HOLD'].includes(order.status) && <button className="plain-link" onClick={() => cancel(order.orderId)}>Yêu cầu hủy</button>}</article>)}</div><div className="pc-pagination"><button disabled={!page} onClick={() => setPage(page - 1)}>Trước</button><span>Trang {page + 1}</span><button disabled={(page + 1) * orders.size >= orders.totalItems} onClick={() => setPage(page + 1)}>Sau</button></div></>}</main>;
}
