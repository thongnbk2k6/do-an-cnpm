import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import MainLayout from "../components/layout/MainLayout/MainLayout";
import AdminLayout from "../components/layout/AdminLayout/AdminLayout";
import RequireAuth from "../features/auth/RequireAuth";
import CheckoutLayout from "../features/checkout/components/CheckoutLayout";
import { PageLoader } from "../components/ui/Spinner/Spinner";

// Catalog (A)
const HomePage = lazy(() => import("../features/catalog/pages/HomePage/HomePage"));
const ProductListPage = lazy(() => import("../features/catalog/pages/ProductListPage/ProductListPage"));
const ProductDetailPage = lazy(() => import("../features/catalog/pages/ProductDetailPage/ProductDetailPage"));
const ComparePage = lazy(() => import("../features/catalog/pages/ComparePage/ComparePage"));
const PrebuiltPage = lazy(() => import("../features/prebuilt/pages/PrebuiltPage/PrebuiltPage"));
// Auth (A)
const LoginPage = lazy(() => import("../features/auth/pages/LoginPage"));
const RegisterPage = lazy(() => import("../features/auth/pages/RegisterPage"));
const ForgotPasswordPage = lazy(() => import("../features/auth/pages/ForgotPasswordPage"));
// Builder (B)
const BuilderPage = lazy(() => import("../features/builder/pages/BuilderPage/BuilderPage"));
const BuildReviewPage = lazy(() => import("../features/builder/pages/BuildReviewPage/BuildReviewPage"));
const AiBuilderPage = lazy(() => import("../features/builder/pages/AiBuilderPage/AiBuilderPage"));
// Cart / Checkout / Orders (C)
const CartPage = lazy(() => import("../features/cart/pages/CartPage/CartPage"));
const CheckoutPage = lazy(() => import("../features/checkout/pages/CheckoutPage/CheckoutPage"));
const CheckoutResultPage = lazy(() => import("../features/checkout/pages/CheckoutResultPage/CheckoutResultPage"));
const OrderListPage = lazy(() => import("../features/orders/pages/OrderListPage/OrderListPage"));
const OrderDetailPage = lazy(() => import("../features/orders/pages/OrderDetailPage/OrderDetailPage"));
// Account
const AccountLayout = lazy(() => import("../features/account/components/AccountLayout/AccountLayout"));
const ProfilePage = lazy(() => import("../features/account/pages/ProfilePage"));
const AddressesPage = lazy(() => import("../features/account/pages/AddressesPage"));
const SecurityPage = lazy(() => import("../features/account/pages/SecurityPage"));
const SavedBuildsPage = lazy(() => import("../features/builder/pages/SavedBuildsPage/SavedBuildsPage"));
// Admin
const DashboardPage = lazy(() => import("../features/admin/pages/DashboardPage/DashboardPage"));
const AdminProductsPage = lazy(() => import("../features/admin/pages/ProductsPage/ProductsPage"));
const AdminCategoriesPage = lazy(() => import("../features/admin/pages/CategoriesPage/CategoriesPage"));
const AdminInventoryPage = lazy(() => import("../features/admin/pages/InventoryPage/InventoryPage"));
const AdminOrdersPage = lazy(() => import("../features/admin/pages/OrdersPage/OrdersPage"));
const AdminOrderDetailPage = lazy(() => import("../features/admin/pages/OrderDetailPage/OrderDetailPage"));
const AdminUsersPage = lazy(() => import("../features/admin/pages/UsersPage/UsersPage"));
const AdminAuditPage = lazy(() => import("../features/admin/pages/AuditPage/AuditPage"));
const AdminCompatibilityRulesPage = lazy(() => import("../features/admin/pages/CompatibilityRulesPage/CompatibilityRulesPage"));
const AdminPaymentReviewsPage = lazy(() => import("../features/admin/pages/PaymentReviewsPage/PaymentReviewsPage"));
const AdminFlashSalesPage = lazy(() => import("../features/flashsale/admin/AdminFlashSalesPage"));
const CrmOverviewPage = lazy(() => import("../features/crm/pages/CrmOverviewPage"));
const CrmCustomersPage = lazy(() => import("../features/crm/pages/CrmCustomersPage"));
const CrmCustomerDetailPage = lazy(() => import("../features/crm/pages/CrmCustomerDetailPage"));
const CrmNoticesPage = lazy(() => import("../features/crm/pages/CrmNoticesPage"));
const WatchesPage = lazy(() => import("../features/crm/pages/WatchesPage"));
const CrmCampaignsPage = lazy(() => import("../features/crm/pages/CrmCampaignsPage"));
const UnsubscribePage = lazy(() => import("../features/crm/pages/UnsubscribePage"));
const AdminReportsPage = lazy(() => import("../features/admin/pages/ReportsPage/ReportsPage"));
const DealsPage = lazy(() => import("../features/deals/DealsPage"));
const InfoPage = lazy(() => import("../features/info/InfoPage"));
const ComingSoonPage = lazy(() => import("../features/misc/ComingSoonPage"));
const NotFoundPage = lazy(() => import("../features/misc/NotFoundPage"));
const ForbiddenPage = lazy(() => import("../features/misc/ForbiddenPage"));

const STAFF = ["STAFF", "OWNER"];
/** Trang hướng dẫn / hỗ trợ / chính sách (nội dung ở features/info/infoContent.js). */
const INFO_SLUGS = ["guides", "shipping-policy", "payment", "returns", "warranty", "privacy", "about", "contact"];
const guard = (el, roles) => <RequireAuth roles={roles}>{el}</RequireAuth>;

/** Toàn bộ route của app. Mã màn hình theo Figma ghi ở comment. */
export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<MainLayout />}>
        <Route index element={<HomePage />} /> {/* CUS-01 */}
        <Route path="products" element={<ProductListPage />} /> {/* CUS-02 */}
        <Route path="products/:id" element={<ProductDetailPage />} /> {/* CUS-03 */}
        <Route path="compare" element={<ComparePage />} /> {/* CUS-04 */}
        <Route path="prebuilt" element={<PrebuiltPage />} /> {/* PC lắp sẵn (combo) */}
        <Route path="deals" element={<DealsPage />} /> {/* Deals: flash sale đang diễn ra */}
        {INFO_SLUGS.map((slug) => (
          <Route key={slug} path={slug} element={<InfoPage slug={slug} />} />
        ))}

        <Route path="builder" element={<BuilderPage />} /> {/* BLD-01 */}
        <Route path="builder/ai" element={<AiBuilderPage />} /> {/* BLD-02 */}
        <Route path="builder/:buildId/review" element={guard(<BuildReviewPage />)} /> {/* BLD-03 */}

        <Route path="cart" element={<CartPage />} /> {/* CRT-01 */}
        <Route path="checkout/result/:orderId" element={guard(<CheckoutResultPage />)} /> {/* CHK-02 */}

        <Route path="account" element={guard(<AccountLayout />)}>
          <Route index element={<Navigate to="profile" replace />} />
          <Route path="profile" element={<ProfilePage />} /> {/* ACC-01 */}
          <Route path="addresses" element={<AddressesPage />} /> {/* ACC-02 */}
          <Route path="security" element={<SecurityPage />} /> {/* ACC-03 */}
          <Route path="orders" element={<OrderListPage />} /> {/* ORD-01 */}
          <Route path="orders/:orderId" element={<OrderDetailPage />} /> {/* ORD-02 */}
          <Route path="builds" element={<SavedBuildsPage />} /> {/* BLD-04 */}
          <Route path="watches" element={<WatchesPage />} /> {/* CRM: sản phẩm theo dõi */}
        </Route>

        <Route path="unsubscribe" element={<UnsubscribePage />} /> {/* CRM: hủy nhận email gợi ý từ link email */}
        <Route path="403" element={<ForbiddenPage />} />
        <Route path="*" element={<ComingSoonPage />} />
      </Route>

      <Route path="admin" element={guard(<AdminLayout />, STAFF)}>
        <Route index element={<DashboardPage />} />
        <Route path="products" element={<AdminProductsPage />} />
        <Route path="categories" element={<AdminCategoriesPage />} />
        <Route path="inventory" element={<AdminInventoryPage />} />
        <Route path="flash-sales" element={<AdminFlashSalesPage list />} />
        <Route path="flash-sales/new" element={<AdminFlashSalesPage />} />
        <Route path="flash-sales/:id" element={<AdminFlashSalesPage />} />
        <Route path="orders" element={<AdminOrdersPage />} /> {/* ADM-07 */}
        <Route path="orders/:orderId" element={<AdminOrderDetailPage />} /> {/* ADM-08 */}
        <Route path="users" element={guard(<AdminUsersPage />, ["OWNER"])} />
        <Route path="audit" element={guard(<AdminAuditPage />, ["OWNER"])} />
        <Route path="reports" element={guard(<AdminReportsPage />, ["OWNER"])} /> {/* ADM-10 */}
        <Route path="payment-reviews" element={<AdminPaymentReviewsPage />} />
        <Route path="compatibility" element={<AdminCompatibilityRulesPage />} />
        {/* CRM: quyền CRM_MARKETING do backend kiểm tra; thiếu quyền thì trang hiện thông báo 403 */}
        <Route path="crm" element={<CrmOverviewPage />} />
        <Route path="crm/customers" element={<CrmCustomersPage />} />
        <Route path="crm/customers/:customerId" element={<CrmCustomerDetailPage />} />
        <Route path="crm/notices" element={<CrmNoticesPage />} />
        <Route path="crm/campaigns" element={<CrmCampaignsPage />} />
        <Route path="*" element={<ComingSoonPage admin />} />
      </Route>

      {/* Checkout: header tối giản */}
      <Route element={guard(<CheckoutLayout />)}>
        <Route path="checkout" element={<CheckoutPage />} /> {/* CHK-01 */}
      </Route>

      {/* Auth: layout chia đôi riêng, không có header */}
      <Route path="login" element={<Suspense fallback={<PageLoader />}><LoginPage /></Suspense>} /> {/* AUTH-01 */}
      <Route path="register" element={<Suspense fallback={<PageLoader />}><RegisterPage /></Suspense>} /> {/* AUTH-02 */}
      <Route path="forgot-password" element={<Suspense fallback={<PageLoader />}><ForgotPasswordPage /></Suspense>} /> {/* AUTH-03 */}

      <Route path="404" element={<Suspense fallback={<PageLoader />}><NotFoundPage /></Suspense>} />
    </Routes>
  );
}
