import catalog from "../api/mocks/catalog.json";

// Ảnh mẫu được đặt tên theo SKU trong public/images/products.
// Chỉ áp dụng cho catalog mẫu; URL do backend trả về luôn được ưu tiên.
const imageBySku = Object.fromEntries(catalog.products.map((p) => [p.sku, `/images/products/${p.sku.toLowerCase()}.webp`]));
const imageById = Object.fromEntries(catalog.products.map((p) => [p.id, imageBySku[p.sku]]));

export function productImage(product) {
  return product?.imageUrl || imageBySku[product?.sku] || imageById[product?.id] || null;
}

export function seedProductImage(productId) {
  return imageById[productId] || null;
}

export function withProductImage(product) {
  return product ? { ...product, imageUrl: productImage(product) } : product;
}

export function withProductImages(page) {
  return { ...page, items: page.items.map(withProductImage) };
}
