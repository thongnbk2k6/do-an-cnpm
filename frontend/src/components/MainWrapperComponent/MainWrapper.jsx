import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useCategory } from '../../Hooks/useCategory';
import { useProducts } from '../../Hooks/useProducts';
import ProductList from '../ProductComponent/ProductListComponent/ProductListComponent';
export default function MainWrapper({ onProductDetail }) {
  const [selectedCategory] = useCategory();
  const [searchParams] = useSearchParams();
  const keyword = searchParams.get('keyword') || '';
  const [page, setPage] = useState(1);
  useEffect(() => setPage(1), [selectedCategory, keyword]);
  const { data, isLoading, error } = useProducts(selectedCategory, page, keyword);
  return <main className="main-wrapper"><div className="container" id="trangchu">
    <div className="home-slider pc-hero"><span>SMART PC BUILDER</span><h1>Linh kiện tốt.<br/>Cấu hình đúng nhu cầu.</h1><p>Khám phá linh kiện cho góc máy của bạn.</p><a href="#home-products">Xem sản phẩm →</a></div>
    <div className="home-service" id="home-service">
      <div className="home-service-item"><div className="home-service-item-content"><h4>LINH KIỆN PC</h4><p>Lựa chọn theo nhu cầu</p></div></div>
      <div className="home-service-item"><div className="home-service-item-content"><h4>THÔNG SỐ RÕ RÀNG</h4><p>Xem chi tiết sản phẩm</p></div></div>
      <div className="home-service-item"><div className="home-service-item-content"><h4>THEO DÕI ĐƠN HÀNG</h4><p>Cập nhật trong tài khoản</p></div></div>
    </div>
    {isLoading ? <p>Đang tải sản phẩm...</p> : error ? <p role="alert">Không thể tải sản phẩm. Vui lòng kiểm tra kết nối backend.</p> : <ProductList products={data?.products || []} onProductDetail={onProductDetail} />}
    <div className="page-nav"><ul className="page-nav-list">{Array.from({length: data?.totalPages || 0}, (_, i) => <li key={i} className={`page-nav-item ${page === i + 1 ? 'active' : ''}`}><button type="button" onClick={() => setPage(i + 1)}>{i + 1}</button></li>)}</ul></div>
  </div></main>;
}
