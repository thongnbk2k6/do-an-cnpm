import { useMatches } from 'react-router-dom';

/**
 * Gom breadcrumb từ `handle.crumb` của các route đang khớp.
 * crumb là chuỗi hoặc hàm `(params) => chuỗi` (ví dụ mã đơn hàng).
 */
export function useCrumbs() {
  return useMatches()
    .filter((match) => match.handle?.crumb)
    .map((match) => ({
      label: typeof match.handle.crumb === 'function' ? match.handle.crumb(match.params) : match.handle.crumb,
      to: match.pathname,
    }));
}
