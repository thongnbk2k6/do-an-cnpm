import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocation, useNavigate } from "react-router-dom";
import { cartApi } from "../../../api/cartApi";
import { useAuth } from "../../auth/AuthContext";
import { useToast } from "../../../components/ui/Toast/ToastContext";

export const CART_KEY = ["cart"];

export function useCart() {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: CART_KEY, queryFn: cartApi.get, enabled: isAuthenticated });
}

/** Số lượng sản phẩm trong giỏ (cho badge header). */
export function useCartCount() {
  const { data } = useCart();
  return data?.items?.reduce((s, i) => s + i.quantity, 0) || 0;
}

function useCartMutation(fn) {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: fn,
    onSuccess: (cart) => qc.setQueryData(CART_KEY, cart),
    onError: (e) => toast.error(e.message),
  });
}

export const useUpdateCartItem = () => useCartMutation(({ productId, quantity }) => cartApi.updateItem(productId, quantity));
export const useRemoveCartItem = () => useCartMutation((productId) => cartApi.removeItem(productId));

/** Thêm vào giỏ; nếu chưa đăng nhập thì chuyển tới /login và quay lại trang hiện tại. */
export function useAddToCart() {
  const qc = useQueryClient();
  const toast = useToast();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const mutation = useMutation({
    mutationFn: ({ productId, quantity = 1 }) => cartApi.addItem(productId, quantity),
    onSuccess: (cart) => {
      qc.setQueryData(CART_KEY, cart);
      toast.success("Đã thêm vào giỏ hàng", { action: { label: "Xem giỏ", to: "/cart" } });
    },
    onError: (e) => toast.error(e.message),
  });
  const add = (productId, quantity = 1) => {
    if (!isAuthenticated) {
      toast.info("Vui lòng đăng nhập để thêm vào giỏ hàng");
      navigate(`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`);
      return;
    }
    mutation.mutate({ productId, quantity });
  };
  return { add, isPending: mutation.isPending, pendingId: mutation.variables?.productId };
}
