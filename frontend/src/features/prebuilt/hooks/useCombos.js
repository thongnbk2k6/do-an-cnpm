import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocation, useNavigate } from "react-router-dom";
import { comboApi } from "../../../api/comboApi";
import { useAuth } from "../../auth/AuthContext";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { CART_KEY } from "../../cart/hooks/useCart";

export function useCombos(useCase) {
  return useQuery({ queryKey: ["combos", useCase || "ALL"], queryFn: () => comboApi.list(useCase), staleTime: 60 * 1000 });
}

/** Thêm cả combo vào giỏ; chưa đăng nhập thì chuyển tới /login rồi quay lại. */
export function useAddComboToCart() {
  const qc = useQueryClient();
  const toast = useToast();
  const { isAuthenticated, isStaff } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const mutation = useMutation({
    mutationFn: (comboId) => comboApi.addToCart(comboId),
    onSuccess: (cart) => {
      qc.setQueryData(CART_KEY, cart);
      toast.success("Đã thêm cấu hình vào giỏ hàng", { action: { label: "Xem giỏ", to: "/cart" } });
    },
    onError: (e) => toast.error(e.message),
  });
  const add = (comboId) => {
    if (!isAuthenticated) {
      toast.info("Vui lòng đăng nhập để thêm vào giỏ hàng");
      navigate(`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`);
      return;
    }
    if (isStaff) {
      toast.warning("Tài khoản nhân viên không thể mua hàng");
      return;
    }
    mutation.mutate(comboId);
  };
  return { add, isPending: mutation.isPending, pendingId: mutation.variables };
}
