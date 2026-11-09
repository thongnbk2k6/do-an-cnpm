import HomePage from "../pages/HomePage/HomePage";
import NotFoundPage from "../pages/NotFoundPage/NotFoundPage";
import OrderPage from "../pages/OrderPage/OrderPage";
import AuthPage from "../pages/AuthPage/AuthPage.jsx";
import CartPage from "../pages/CartPage/CartPage.jsx";
import AdminPage from "../pages/AdminPage/AdminPage.jsx";

export const routes = [
  { path: "/cart", page: CartPage, isShowHeader: true },
  { path: "/admin", page: AdminPage, isShowHeader: true },
  {
    path: "/",
    page: HomePage,
    isShowHeader: true,
  },
  {
    path: "/order",
    page: OrderPage,
    isShowHeader: true,
  },
  {
    path: "/products",
    page: HomePage,
    isShowHeader: true,
  },
  {
    path: "/auth", // For signup and signin
    page: AuthPage,
    isShowHeader: true,
  },
  {
    path: "*",
    page: NotFoundPage,
  },
];
