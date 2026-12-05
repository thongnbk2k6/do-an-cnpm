import { useLocation } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import { useAuth } from "../../auth/AuthContext";
import { USE_MOCK } from "../../../api/httpClient";
import { useToggleWatch, useWatchStatus } from "../hooks/useWatch";

/**
 * Nút 🔔 theo dõi giá & hàng trên trang sản phẩm.
 * Chưa đăng nhập → sang trang đăng nhập rồi quay lại; staff / chế độ mock → ẩn.
 */
export default function WatchButton({ productId, outOfStock = false, className = "" }) {
  const { user } = useAuth();
  const location = useLocation();
  const { data: status, isLoading } = useWatchStatus(productId);
  const toggle = useToggleWatch();

  if (USE_MOCK || (user && user.role !== "CUSTOMER")) return null;

  const label = outOfStock ? "Báo khi có hàng" : "Theo dõi giá & hàng";
  if (!user) {
    return (
      <Button variant="secondary" icon="bell" className={className}
              to={`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`}>
        {label}
      </Button>
    );
  }
  const watching = !!status?.watching;
  return (
    <Button
      variant={watching ? "outline" : "secondary"}
      icon={watching ? "check" : "bell"}
      className={className}
      loading={isLoading || toggle.isPending}
      aria-pressed={watching}
      title={watching ? "Bấm để bỏ theo dõi" : "Nhận email khi giảm giá, có hàng hoặc cập nhật"}
      onClick={() => toggle.mutate({ productId, watch: !watching })}
    >
      {watching ? "Đang theo dõi" : label}
    </Button>
  );
}
