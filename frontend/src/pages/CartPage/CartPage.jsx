import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { vnd } from '../../utils/vnd';

export default function CartPage() {
  const { auth, request } = useAuth();
  const navigate = useNavigate();
  const [cart, setCart] = useState(null), [message, setMessage] = useState(''), [busy, setBusy] = useState(false);
  const [preview, setPreview] = useState(null);
  const [address, setAddress] = useState({ recipientName: '', phone: '', street: '', ward: '', province: '' });
  const load = useCallback(async () => { if (!auth) return; try { setCart(await request('/cart')); } catch (e) { setMessage(e.message); } }, [auth, request]);
  useEffect(() => { load(); }, [load]);
  const update = async (id, quantity) => { setBusy(true); setPreview(null); try { setCart(await request(`/cart/items/${id}`, quantity == null ? { method: 'DELETE' } : { method: 'PATCH', body: JSON.stringify({ quantity }) })); setMessage(''); } catch (e) { setMessage(e.message); } finally { setBusy(false); } };
  const review = async () => { setBusy(true); try { const data = await request('/checkout/previews', { method: 'POST' }); setCart(data); if (!data.items.length || data.items.some(i => !i.available)) throw new Error('Giỏ hàng trống hoặc có sản phẩm không đủ hàng.'); setPreview(data); setMessage('Kiểm tra thông tin và xác nhận đặt hàng.'); } catch (e) { setPreview(null); setMessage(e.message); } finally { setBusy(false); } };
  const place = async e => { e.preventDefault(); if (!preview) return; setBusy(true); try { await request('/orders', { method: 'POST', body: JSON.stringify({ shippingAddress: address, paymentMethod: 'COD', confirmedTotal: preview.total }) }); navigate('/order'); } catch (error) { setMessage(`${error.message} Hãy kiểm tra lại giỏ hàng.`); setPreview(null); await load(); } finally { setBusy(false); } };
  if (!auth) return <main className="container pc-page"><h2>Giỏ hàng</h2><p>Vui lòng <Link to="/auth?action=login">đăng nhập</Link> để xem giỏ hàng.</p></main>;
  return <main className="container pc-page"><h2>Giỏ hàng của bạn</h2>{message && <p role="status" className="pc-notice">{message}</p>}
    {!cart ? <p>Đang tải giỏ hàng...</p> : !cart.items.length ? <p>Giỏ hàng của bạn đang trống. <Link to="/">Xem sản phẩm</Link></p> : <><div className="pc-table-wrap"><table className="pc-table"><thead><tr><th>Sản phẩm</th><th>Đơn giá</th><th>Số lượng</th><th>Thành tiền</th><th/></tr></thead><tbody>{cart.items.map(item => <tr key={item.productId}><td>{item.name}{!item.available && <small className="pc-error"> Không đủ hàng</small>}</td><td>{vnd(item.price)}</td><td><div className="quantity-controls"><button disabled={busy || item.quantity <= 1} onClick={() => update(item.productId, item.quantity - 1)}>−</button><span>{item.quantity}</span><button disabled={busy} onClick={() => update(item.productId, item.quantity + 1)}>+</button></div></td><td>{vnd(item.subtotal)}</td><td><button className="plain-link" disabled={busy} onClick={() => update(item.productId, null)}>Xóa</button></td></tr>)}</tbody></table></div>
      <p className="pc-total">Tổng cộng: <strong>{vnd(cart.total)}</strong></p>
      <button className="pc-button" disabled={busy} onClick={review}>Kiểm tra thanh toán</button>
      {preview && <form className="pc-checkout" onSubmit={place}><h3>Địa chỉ nhận hàng</h3><p>Thanh toán khi nhận hàng (COD)</p><div className="pc-form-grid">{[['recipientName','Họ tên người nhận'],['phone','Số điện thoại'],['street','Địa chỉ'],['ward','Phường / xã'],['province','Tỉnh / thành phố']].map(([key,label]) => <label key={key}>{label}<input required value={address[key]} onChange={e => setAddress({ ...address, [key]: e.target.value })}/></label>)}</div><p>Tổng đã xác nhận: <strong>{vnd(preview.total)}</strong></p><button className="pc-button" disabled={busy}>Xác nhận đặt hàng</button></form>}</>}
  </main>;
}
