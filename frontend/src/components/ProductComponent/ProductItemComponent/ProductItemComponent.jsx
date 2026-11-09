import React from "react";

function ProductItem({ product, onDetail }) {
  if (!product) return null;

  const name = product.name || "No name";
  const price = product.price ?? 0;
  const img = product.imageUrl;


  return (
    <div className="col-product">
      <article className="card-product">
        <div className="card-header">
          <button type="button"
            className="card-image-link"
            onClick={(e) => {
              e.preventDefault();
              onDetail(product.id);
            }}
          >
            {img ? <img className="card-image" src={img} alt={name} /> : <div className="pc-placeholder">PC</div>}

          </button>
        </div>
        <div className="food-info">
          <div className="card-content">
            <div className="card-title">
              <button type="button"
                className="card-title-link"
                onClick={(e) => {
                  e.preventDefault();
                  onDetail(product.id);
                }}
              >
                {name}

              </button>
            </div>
          </div>
          <div className="card-footer">
            <div className="product-price">
              <span className="current-price">
                {price.toLocaleString("vi-VN")}₫

              </span>
            </div>
            <div className="product-buy">
              <button
                onClick={() => onDetail(product.id)}
                className="card-button order-item"
              >
                <i className="fa-solid fa-cart-shopping"></i> Xem chi tiết
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>
  );
}

export default ProductItem;
