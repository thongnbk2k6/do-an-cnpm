import React, { useState } from "react";
import MainWrapperComponent from "../../components/MainWrapperComponent/MainWrapper";
import ProductDetailsComponent from "../../components/ProductComponent/ProductDetailsComponent/ProductDetailsComponent";
import { useToast } from "../../context/ToastContext";
import { useAuth } from "../../context/AuthContext";
import { useNavigate } from "react-router-dom";

function HomePage() {
  const [modalOpen, setModalOpen] = useState(false);
  const [selectedProduct, setSelectedProduct] = useState(null);
  const { showToast } = useToast();
  const { auth, request } = useAuth();
  const navigate = useNavigate();

  const handleOpenProductDetail = (product) => {
    setSelectedProduct(product);
    setModalOpen(true);
    document.body.style.overflow = "hidden";
  };

  const handleCloseModal = () => {
    setModalOpen(false);
    document.body.style.overflow = "auto";
  };

  const handleAddToCart = async (quantity, goToCart = false) => {
    if (!auth) {
      showToast({
        title: "Warning",
        message: "Chưa đăng nhập tài khoản !",
        type: "warning",
        duration: 3000,
      });
      navigate('/auth?action=login');
      return;
    }
    try {
      await request('/cart/items', { method: 'POST', body: JSON.stringify({ productId: selectedProduct.id, quantity }) });
      handleCloseModal();
      if (goToCart) navigate('/cart');
      else showToast({ title: 'Giỏ hàng', message: 'Đã thêm sản phẩm vào giỏ hàng.', type: 'success' });
    } catch (error) { showToast({ title: 'Không thể thêm sản phẩm', message: error.message, type: 'error' }); }
  };

  const handleOrderNow = quantity => handleAddToCart(quantity, true);

  return (
    <>
      <MainWrapperComponent onProductDetail={handleOpenProductDetail} />

      {/* Modal với class open khi modalOpen = true */}
      <div className={`modal product-detail${modalOpen ? " open" : ""}`}>
        <button className="modal-close close-popup" onClick={handleCloseModal}>
          <i className="fa-thin fa-xmark"></i>
        </button>
        <div className="modal-container mdl-cnt" id="product-detail-content">
          {selectedProduct && (
            <ProductDetailsComponent
              product={selectedProduct}
              onClose={handleCloseModal}
              onAddToCart={handleAddToCart}
              onOrderNow={handleOrderNow}
            />
          )}
        </div>
      </div>
    </>
  );
}

export default HomePage;
