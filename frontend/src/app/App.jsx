<<<<<<< HEAD
import { createBrowserRouter, Navigate, RouterProvider } from 'react-router-dom';
import CustomerLayout from './layouts/CustomerLayout.jsx';
import CheckoutLayout from './layouts/CheckoutLayout.jsx';
import AccountLayout from './layouts/AccountLayout.jsx';
import AdminLayout from './layouts/AdminLayout.jsx';
import PlaceholderPage from '../pages/PlaceholderPage.jsx';
import CheckoutForm from '../features/checkout/CheckoutForm';
import AdminOrderList from '../features/administration/AdminOrderList';
import Cart from '../features/cart/Cart';
import OrderDetail from '../features/orders/OrderDetail';

const placeholder = (title, screen) => <div className="container"><PlaceholderPage title={title} screen={screen} /></div>;

// handle.crumb: breadcrumb cho AccountLayout/AdminLayout (xem layouts/useCrumbs.js).
const router = createBrowserRouter([
  {
    element: <CustomerLayout />,
    children: [
      { index: true, element: <Navigate to="/builder" replace /> },
      { path: 'builder', element: placeholder('Build PC thủ công', 'BLD-01') },
      { path: 'builds/:buildId', element: placeholder('Build Review', 'BLD-03') },
      { path: 'cart', element: <Cart /> },
      {
        path: 'account',
        element: <AccountLayout />,
        handle: { crumb: 'Tài khoản' },
        children: [
          { index: true, element: <Navigate to="/account/profile" replace /> },
          { path: 'profile', element: <PlaceholderPage title="Hồ sơ" />, handle: { crumb: 'Hồ sơ' } },
          { path: 'addresses', element: <PlaceholderPage title="Địa chỉ" />, handle: { crumb: 'Địa chỉ' } },
          { path: 'security', element: <PlaceholderPage title="Bảo mật" />, handle: { crumb: 'Bảo mật' } },
          { path: 'builds', element: <PlaceholderPage title="Build đã lưu" screen="BLD-04" />, handle: { crumb: 'Build đã lưu' } },
          {
            path: 'orders',
            handle: { crumb: 'Đơn hàng' },
            children: [
              { index: true, element: <PlaceholderPage title="Đơn hàng" screen="ORD-01" /> },
              { path: ':orderId', element: <OrderDetail />, handle: { crumb: ({ orderId }) => `#${orderId}` } },
            ],
          },
        ],
      },
      { path: '*', element: placeholder('Không tìm thấy trang') },
    ],
  },
  {
    path: 'checkout',
    element: <CheckoutLayout />,
    children: [
      // ĐÃ LẮP RÁP FORM CHECKOUT VÀO ĐÂY (TRUYỀN TẠM TỔNG TIỀN ĐỂ TEST)
      { 
        index: true, 
        element: <CheckoutForm totalAmount={50000000} onSuccess={(res) => alert("Đặt hàng thành công!\n" + JSON.stringify(res))} /> 
      },
      { path: 'success/:orderId', element: placeholder('Đặt hàng thành công', 'CHK-02') },
    ],
  },
  {
    path: 'admin',
    element: <AdminLayout />,
    handle: { crumb: 'Admin' },
    children: [
      { index: true, element: <PlaceholderPage title="Dashboard" />, handle: { crumb: 'Dashboard' } },
      {
        path: 'orders',
        handle: { crumb: 'Đơn hàng' },
        children: [
          // ĐÃ LẮP RÁP BẢNG ADMIN ORDER VÀO ĐÂY
          { index: true, element: <AdminOrderList /> },
          { path: ':orderId', element: <PlaceholderPage title="Chi tiết đơn" screen="ADM-08" />, handle: { crumb: ({ orderId }) => `#${orderId}` } },
        ],
      },
      { path: '*', element: <PlaceholderPage title="Trang quản trị" /> },
    ],
  },
]);

export default function App() {
  return <RouterProvider router={router} />;
}
=======
import AppProviders from "./providers";
import AppRoutes from "./router";
import RouteErrorBoundary from "./RouteErrorBoundary";

export default function App() {
  return (
    <AppProviders>
      <RouteErrorBoundary><AppRoutes /></RouteErrorBoundary>
    </AppProviders>
  );
}
>>>>>>> sprint1
