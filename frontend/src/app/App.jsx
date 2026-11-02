import { createBrowserRouter, Navigate, RouterProvider } from 'react-router-dom';
import CustomerLayout from './layouts/CustomerLayout.jsx';
import CheckoutLayout from './layouts/CheckoutLayout.jsx';
import AccountLayout from './layouts/AccountLayout.jsx';
import AdminLayout from './layouts/AdminLayout.jsx';
import PlaceholderPage from '../pages/PlaceholderPage.jsx';

const placeholder = (title, screen) => <div className="container"><PlaceholderPage title={title} screen={screen} /></div>;

// handle.crumb: breadcrumb cho AccountLayout/AdminLayout (xem layouts/useCrumbs.js).
const router = createBrowserRouter([
  {
    element: <CustomerLayout />,
    children: [
      { index: true, element: <Navigate to="/builder" replace /> },
      { path: 'builder', element: placeholder('Build PC thủ công', 'BLD-01') },
      { path: 'builds/:buildId', element: placeholder('Build Review', 'BLD-03') },
      { path: 'cart', element: placeholder('Giỏ hàng', 'CRT-01') },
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
              { path: ':orderId', element: <PlaceholderPage title="Chi tiết đơn" screen="ORD-02" />, handle: { crumb: ({ orderId }) => `#${orderId}` } },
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
      { index: true, element: placeholder('Thanh toán', 'CHK-01') },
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
          { index: true, element: <PlaceholderPage title="Đơn hàng" screen="ADM-07" /> },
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
