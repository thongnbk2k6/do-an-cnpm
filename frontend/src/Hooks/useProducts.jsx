import { useQuery } from '@tanstack/react-query';
export function useProducts(category = 'all', page = 1, keyword = '') {
  return useQuery({ queryKey: ['products', category, page, keyword], queryFn: async () => {
    const params = new URLSearchParams({ page: String(page - 1), size: '12' });
    if (category !== 'all') params.set('category', category);
    if (keyword) params.set('keyword', keyword);
    const res = await fetch(`/api/v1/products?${params}`);
    if (!res.ok) throw new Error('Không thể tải sản phẩm.');
    const data = await res.json();
    return { products: data.items || [], totalPages: Math.ceil(data.totalItems / data.size) };
  }});
}
export function formatPrice(price) { return Number(price || 0).toLocaleString('vi-VN', { style: 'currency', currency: 'VND' }); }
