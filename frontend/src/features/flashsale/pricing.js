/**
 * Giá hiển thị của một ProductResponse.
 * Backend giữ `price` là giá thường; `flashSale` (có thể null) mô tả suất sale:
 *   reason null -> đang áp giá sale; "SOLD_OUT" -> hết suất, bán giá thường.
 * -> {price, originalPrice, sale} : sale = flashSale nếu đang áp, ngược lại null.
 */
export function displayPrice(product) {
  const fs = product?.flashSale;
  if (fs && !fs.reason) return { price: fs.salePrice, originalPrice: product.price, sale: fs };
  return { price: product?.price, originalPrice: product?.originalPrice, sale: null };
}

/** Phần trăm đã bán (0..100) để vẽ thanh tiến độ. */
export function soldPercent(fs) {
  if (!fs?.quota) return 0;
  return Math.min(100, Math.round((fs.sold / fs.quota) * 100));
}

/** Màu chủ đạo của chiến dịch dưới dạng biến CSS; thiếu màu thì dùng màu thương hiệu. */
export function saleThemeStyle(sale) {
  return sale?.themeColor ? { "--sale-accent": sale.themeColor } : undefined;
}
