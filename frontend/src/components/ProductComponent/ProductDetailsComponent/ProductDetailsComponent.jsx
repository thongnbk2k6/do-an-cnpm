import React, { useEffect, useState } from 'react';
import { vnd } from '../../../utils/vnd';
export default function ProductDetailsComponent({ product, onAddToCart, onOrderNow }) {
  const [quantity, setQuantity] = useState(1);
  useEffect(() => setQuantity(1), [product?.id]);
  if (!product) return null;
  return <><div className="modal-header">{product.imageUrl ? <img className="product-image" src={product.imageUrl} alt={product.name}/> : <div className="pc-placeholder">PC</div>}</div>
    <div className="modal-body"><h2 className="product-title">{product.name}</h2><p>{product.brand} · {product.category}</p>
      <div className="product-control"><div className="priceBox"><span className="current-price">{vnd(product.price)}</span></div>
      <div className="buttons_added"><input type="number" className="input-qty" min="1" max={Math.max(1, product.availableQuantity)} value={quantity} onChange={e => setQuantity(Math.max(1, Math.min(product.availableQuantity || 1, Number(e.target.value) || 1)))} /></div></div>
      <p className="product-description">{product.description}</p><p>{product.availableQuantity > 0 ? `Còn ${product.availableQuantity} sản phẩm` : 'Hết hàng'}</p>
      {product.specifications && <dl>{Object.entries(product.specifications).map(([key,value]) => <div key={key}><dt>{key}</dt><dd>{String(value)}</dd></div>)}</dl>}</div>
    <div className="modal-footer"><div className="price-total"><span>Thành tiền</span><span className="price">{vnd(product.price * quantity)}</span></div><div className="modal-footer-control">
      <button className="button-dathangngay" disabled={!product.availableQuantity} onClick={() => onOrderNow(quantity)}>Mua ngay</button>
      <button className="button-dat" disabled={!product.availableQuantity} onClick={() => onAddToCart(quantity)}>Thêm vào giỏ</button></div></div></>;
}
