const vnd = new Intl.NumberFormat('vi-VN');

/** 8490000 → "8.490.000đ" (số tiền nguyên VND, báo cáo 3.4.1). */
export function formatPrice(amount) {
  return `${vnd.format(amount)}đ`;
}
