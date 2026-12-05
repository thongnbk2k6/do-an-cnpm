# Smart PC Builder — Frontend

React 19 (Create React App) · React Router 6 · TanStack Query 5 · CSS Modules.
UI dựng theo Figma [website-design](https://www.figma.com/design/210rWL1r9dtFJ69ECeqNvk/website-design) (trang *UI Component*, *Userpage2*, *Adminpage2*).

## Chạy

```bash
npm install
npm start                       # http://localhost:3000
npm test -- --watchAll=false    # smoke test toàn app (chạy trên mock)
npm run build
```

### Mock ↔ backend thật

| `.env.development`         | Hành vi                                                                 |
| -------------------------- | ----------------------------------------------------------------------- |
| `REACT_APP_USE_MOCK=true`  | Mọi request đi vào mock server trong trình duyệt (`src/api/mocks`), không cần Spring Boot. |
| `REACT_APP_USE_MOCK=false` | Gọi backend thật `/api/v1/...` qua proxy `http://localhost:8080` (`package.json` → `proxy`). |

Tài khoản mock (giống `backend/db/init/006_seed.sql`): `customer@smartpc.vn / Customer@123`, `admin@smartpc.vn / Admin@123` (OWNER), `staff@smartpc.vn / Staff@123` (chỉ có ở mock).
Catalog mock (`src/api/mocks/catalog.json`) sinh trực tiếp từ file seed SQL nên khớp dữ liệu DB.
Gõ `#error` trong ô chat Build with AI để giả lập lỗi AI.

## Cấu trúc thư mục

```
src/
  app/                  App.jsx, providers.jsx (Router, Query, Auth, Toast), router.jsx (toàn bộ route + mã màn hình Figma)
  api/                  ⭐ chỗ DUY NHẤT nói chuyện với backend
    httpClient.js       baseURL /api/v1, Bearer token, tự refresh khi 401, ApiError {status, code, message}
    tokenStore.js       session đăng nhập (sessionStorage)
    authApi.js  catalogApi.js  cartApi.js  buildApi.js  orderApi.js  accountApi.js  adminApi.js
    mocks/              mockServer.js (giả lập đúng endpoint + DTO của Spring), catalog.json
  components/
    ui/                 Button, Input/Select/Textarea, Badge, Checkbox, Modal/Drawer, Toast, Icon (50 icon Figma), Spinner,
                        misc (Breadcrumb, Tabs, Chip, Pagination, Card, Alert, EmptyState, QuantityStepper, ProductImage)
    layout/             Header, Footer, CategoryMenu, MainLayout, AdminLayout (sidebar + topbar)
  features/             mỗi feature tự chứa pages/ components/ hooks/
    auth/               AUTH-01..03, AuthContext, RequireAuth
    catalog/            CUS-01..04, ProductCard, CompareBar, compareStore
    builder/            BLD-01..04, BuilderSlot, ComponentSelector, BuildSummary, AI (parsePrompt, GuidedForm), compatibility.js
    cart/               CRT-01, useCart, OrderSummary
    checkout/           CHK-01..02, CheckoutLayout (header tối giản)
    orders/             ORD-01..02
    account/            ACC-01..03, AccountLayout, AddressForm
    admin/              ADM-01/10 Dashboard, ADM-02/03 Sản phẩm, ADM-04 Tồn kho, ADM-13 Danh mục, ADM-07/08 Đơn hàng, Users, Audit
    misc/               404, 403, Coming soon
  styles/               tokens.css (màu/spacing/radius từ Figma variables), global.css
  utils/                format.js (formatVnd, specSummary, nhãn spec), constants.js (category, order status...)
  assets/icons/         SVG icon tải từ Figma (stroke = currentColor)
```

Quy tắc: **page → hook (React Query) → `api/*Api.js` → `httpClient`**. Page không gọi `fetch` trực tiếp.

## Nối backend

1. Đặt `REACT_APP_USE_MOCK=false` (mặc định), chạy Spring Boot ở `:8080`; CRA chuyển tiếp `/api` tới backend. Nếu dùng Docker, nginx chuyển tiếp qua service `backend`.
2. Nếu backend đổi endpoint / tên field → chỉ sửa trong `src/api/*Api.js` (và `mocks/mockServer.js` cho đồng bộ). Shape DTO đang dùng ghi ở JSDoc mỗi file api.
3. Lỗi trả về được đọc từ `message` (hoặc `detail`) của body → hiển thị qua toast / Alert.

### Những gì backend chưa có (FE đã làm UI, hiện chỉ chạy với mock)

| Chức năng                | Endpoint FE đang gọi                         | File                              |
| ------------------------ | -------------------------------------------- | --------------------------------- |
| Hồ sơ, đổi mật khẩu, sổ địa chỉ | `GET/PATCH /me`, `POST /me/password`, `/me/addresses` CRUD | `api/accountApi.js` |
| Quên mật khẩu            | `POST /auth/forgot-password`                 | `api/authApi.js`                  |
| Build bằng AI            | `POST /ai/builds`                            | `api/buildApi.js` (`aiBuildApi`)  |
| Audit log                | `GET /admin/audit`                           | `api/adminApi.js`                 |
| Mã giảm giá, phí ship    | — (UI hiển thị, đang khoá)                    | `OrderSummary.jsx`, `CheckoutPage.jsx` |
| Mã đơn dễ đọc, lý do hủy | field `code`, `cancelReason` trong OrderResponse (FE fallback `#<8 ký tự uuid>`) | `utils/format.js` |

CRM (`features/crm/`: tracking, nút theo dõi sản phẩm, màn hình `/admin/crm/**`, trang `/unsubscribe`) chỉ chạy với backend thật, không có mock; khi bật mock, tracking và nút theo dõi tự tắt. Thiết kế: [`docs/crm.md`](../docs/crm.md).

Checkout với backend thật nhận địa chỉ nhập trực tiếp cho từng đơn; địa chỉ chưa được lưu vào sổ địa chỉ.

Checkout hỗ trợ COD và SePay. SePay xuất hiện khi backend trả `sepay: true` từ `GET /checkout/payment-options`.

Kiểm tra tương thích: kết quả chính thức lấy từ `BuildResponse.compatibility`; `features/builder/compatibility.js` chỉ dùng để **lọc** linh kiện phía client (socket, loại RAM, công suất nguồn, kích thước case/tản).
