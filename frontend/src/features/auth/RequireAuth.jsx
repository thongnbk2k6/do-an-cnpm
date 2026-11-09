import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./AuthContext";

/**
 * Bảo vệ route. Chưa đăng nhập -> /login?redirect=<trang hiện tại> (AUTH-01 "Return to task").
 * roles: giới hạn vai trò, ví dụ ["STAFF","OWNER"].
 */
export default function RequireAuth({ roles, children }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) {
    const redirect = encodeURIComponent(location.pathname + location.search);
    return <Navigate to={`/login?redirect=${redirect}`} replace />;
  }
  if (roles && !roles.includes(user.role)) return <Navigate to="/403" replace />;
  return children;
}
