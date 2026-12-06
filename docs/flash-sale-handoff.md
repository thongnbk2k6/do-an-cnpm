# Flash sale – tài liệu bàn giao cho agent tiếp theo

> Người đọc: một coding agent tiếp tục module flash sale trong repo này.
> Khi xong mỗi giai đoạn, dừng lại để người dùng duyệt (và để Claude rà lại). Không push / tạo PR nếu chưa được yêu cầu.

## 0. Bối cảnh project

- Đồ án Smart PC Builder: backend Spring Boot 4.1 (Java 21, `com.example.backend`), frontend React (CRA, React Query, CSS Modules), PostgreSQL 17.
- Chạy bằng Docker Compose: Nginx (container `frontend`, cổng 3000) load balance round robin tới `backend1/2/3`; backend **không** mở cổng 8080 ra máy. Chỉ `backend1` chạy job `@Scheduled` (`APP_JOBS_ENABLED`).
- DB dùng `ddl-auto=validate`: mọi bảng/cột mới phải có script SQL trong `backend/db/init/NNN_*.sql`, viết **chạy lại nhiều lần không lỗi** (`IF NOT EXISTS`, `ON CONFLICT DO NOTHING`, khối `DO $$` kiểm tra `pg_constraint`), và phải **áp tay vào DB đang chạy** (xem README, mục "Cập nhật database đang chạy").
- Comment và chuỗi giao diện viết **tiếng Việt**, theo phong cách code hiện có. Không thêm abstraction thừa.
- Người dùng muốn: giải thích/kế hoạch trước, code khi được đồng ý; duyệt sau mỗi giai đoạn; hỏi trong chat (không dùng popup câu hỏi).

## 1. Quyết định đã chốt

| Chủ đề | Quyết định |
|---|---|
| Cách mua | Qua giỏ hàng + checkout có sẵn (COD / SePay), không có nút "Mua ngay" riêng |
| Giá | Tính **lúc có request** (`PricingService`), **không bao giờ sửa `products.price`** → hết giờ tự về giá thường, không cần job |
| Số suất đã bán | **Suy diễn** từ `order_items.flash_sale_item_id` (bỏ đơn `CANCELLED`/`REFUNDED` và đơn `PENDING_PAYMENT` quá `reserved_until`) → đơn hủy / SePay hết hạn tự trả suất |
| Chống bán vượt suất | Checkout báo giá **sau khi** khóa khách hàng (giỏ) và các dòng `products` (`PESSIMISTIC_WRITE`). Mọi đơn dùng một suất đều chứa sản phẩm đó nên khóa sản phẩm là đủ |
| Quy tắc áp giá sale cho 1 dòng (số lượng q) | chiến dịch đang diễn ra **và** q ≤ suất còn lại **và** đã mua của khách + q ≤ `per_customer_limit`. Không đạt → cả dòng giá thường, kèm `reason` = `SOLD_OUT` / `LIMIT_REACHED`. Giá sale ≥ giá thường thì bỏ qua sale |
| Lệch giá giữa giỏ và checkout | Dùng cơ chế sẵn có `confirmedTotal` → 409 `PRICE_OR_STOCK_CHANGED`, không lặng lẽ tính số tiền khác |
| Số chiến dịch | **Tối đa 1 chiến dịch PUBLISHED tại một thời điểm** (ràng buộc DB `flash_sales_no_overlap`, EXCLUDE gist trên `tstzrange`) |
| Sửa chiến dịch đã công bố | Không sửa giá/sản phẩm; chỉ **Kết thúc sớm** (`ends_at = now`) hoặc **Hủy** (khi chưa bắt đầu) |
| Quyền | Quyền mới `FLASH_SALE_MANAGE` (`StaffPermission.FLASH_SALE_MANAGE`), OWNER có sẵn (script 018), kiểm tra bằng `StaffAccess.require(staffId, ...)` |
| AI Builder | Tính ngân sách bằng **giá thường** (không đổi `RecommendationService`) |
| `ProductResponse.price` | Luôn là giá thường (admin sửa giá dựa vào nó). Giá sale ở `ProductResponse.flashSale` |
| `CartResponse.Item.price` | Là giá **thực tính** (sale nếu được áp); thêm `originalPrice`, `flashSale` |
| Redis | Làm ở P5, **sau** khi bản chỉ dùng DB chạy đúng; Postgres luôn là nơi quyết định cuối cùng |

## 2. Trạng thái hiện tại (branch `feat/flash-sale`, tách từ `main` sau PR #4)

### P1 – Lõi backend: **ĐÃ COMMIT** (`98526d4`)
- `backend/db/init/018_flash_sales.sql`: bảng `flash_sales` (name, starts_at, ends_at, status DRAFT|PUBLISHED|CANCELLED, badge_text, banner_title, banner_subtitle, banner_image_url, theme_color `#RRGGBB`, created_by, created_at, updated_at), `flash_sale_items` (flash_sale_id, product_id, sale_price, quota, per_customer_limit; UNIQUE(flash_sale_id, product_id); limit ≤ quota), cột `order_items.flash_sale_item_id`, quyền OWNER, seed chiến dịch demo `30000000-0000-0000-0000-000000000001` (30 ngày, 5 sản phẩm).
- Entity: `FlashSale` (có `isLive(now)`, `setSchedule`, `setAppearance`, `setStatus`, `endAt`), `FlashSaleItem` (`update(...)`), `FlashSaleStatus`; `OrderItem` thêm `flashSaleItem` + constructor có `unitPrice`.
- Repository: `FlashSaleRepository.findLive(now)`; `FlashSaleItemRepository.findLiveByProductIds`, `findByFlashSaleId`, `sumUsed`, `sumUsedByCustomer` (projection `UsedQuantity`).
- `service/PricingService`: `flashSales(products, now)` (hiển thị, không gắn khách) và `quote(lines, customerId, now)` (giỏ/checkout). Hằng `RELEASED_STATUSES`.
- `CartService.view` và `OrderService.place` dùng `PricingService`. `ProductService.list/get` gắn `flashSale` (trang admin `listAdmin` thì không).
- `FlashSaleService.current()` + `FlashSaleController` `GET /api/v1/flash-sales/current` (204 nếu không có; đã `permitAll` trong `SecurityConfig`).
- DTO: `dto/product/FlashSaleInfo` (flashSaleId, itemId, campaignName, badgeText, salePrice, originalPrice, discountPercent, quota, sold, remaining, perCustomerLimit, endsAt, reason), `dto/flashsale/CurrentFlashSaleResponse`.
- Test: `service/PricingServiceTest` (unit), `FlashSaleIntegrationTest` (Postgres thật, `@Transactional` rollback; `@BeforeEach` tạm hủy chiến dịch PUBLISHED khác để tránh vi phạm ràng buộc chồng giờ).

### P2 – Giao diện cửa hàng: **ĐÃ CODE, CHƯA COMMIT** (đang nằm trong working tree)
- `frontend/src/api/flashSaleApi.js`, `frontend/src/features/flashsale/` (`hooks/useFlashSale.js`: `useCurrentFlashSale`, `useCountdown`, `useRefreshPricesWhenSaleEnds`, `splitDuration`; `pricing.js`: `displayPrice`, `soldPercent`, `saleThemeStyle`; `components/FlashSale.jsx` + `.module.css`: `Countdown`, `FlashSaleStrip`, `FlashSaleBanner`, `SoldBar`, `SaleBox`, `SaleTag`).
- `FlashSaleStrip` gắn trong `MainLayout` và đặt biến CSS `--sale-accent` lên `<html>` khi có chiến dịch (gỡ khi hết).
- Sửa: `HomePage` (banner + khung `#flash-sale` dữ liệu thật, bỏ countdown giả), `ProductCard`, `ProductRow`, `ProductDetailPage`, `CartPage` (+ CSS module tương ứng), `api/mocks/mockServer.js` (route trả null).
- Đã kiểm: `CI=true npm run build` sạch, 32/32 test frontend pass, container frontend đã build lại. **Chưa xem giao diện bằng trình duyệt** → việc đầu tiên: người dùng xem http://localhost:3000, sửa theo góp ý, rồi commit P2.

## 3. Việc còn lại

### P3 – Trang admin setup flash sale (~0,5–1 ngày)

**Backend** – `controller/AdminFlashSaleController` tại `/api/v1/admin/flash-sales` (SecurityConfig đã chặn `/api/v1/admin/**` cho STAFF/OWNER; mỗi endpoint gọi `access.require(staffId, StaffPermission.FLASH_SALE_MANAGE)`, xem mẫu `CrmCampaignController`). Mở rộng `FlashSaleService` hoặc tạo `AdminFlashSaleService`:

| Method | Path | Ghi chú |
|---|---|---|
| GET | `/` `?status=` | Danh sách: id, name, startsAt, endsAt, status lưu + **phase suy diễn** (`DRAFT`, `SCHEDULED`, `LIVE`, `ENDED`, `CANCELLED`), số sản phẩm, tổng đã bán/tổng quota, doanh thu (sum `unit_price*quantity` các dòng có `flash_sale_item_id` thuộc chiến dịch, bỏ đơn CANCELLED/REFUNDED) |
| GET | `/{id}` | Chi tiết + items (product brief, giá gốc, sale_price, quota, limit, sold, đang giữ (PENDING_PAYMENT còn hạn), doanh thu) |
| GET | `/access` | `{canManage}` để frontend ẩn/hiện menu (mẫu `CrmInsightController` `/access`) |
| POST | `/` | Tạo nháp (DRAFT) |
| PUT | `/{id}` | Sửa toàn bộ nháp: thông tin, thời gian, giao diện, danh sách items (thay thế). Chỉ khi DRAFT |
| DELETE | `/{id}` | Xóa nháp. Chỉ khi DRAFT |
| POST | `/{id}/publish` | DRAFT → PUBLISHED. Kiểm tra: endsAt > now, ≥ 1 item, mọi item hợp lệ; trùng giờ → bắt `DataIntegrityViolationException` của `flash_sales_no_overlap` (hoặc kiểm trước) → 409 thông báo rõ |
| POST | `/{id}/end` | Kết thúc sớm khi LIVE: `endAt(now)` |
| POST | `/{id}/cancel` | Hủy khi SCHEDULED (chưa bắt đầu) hoặc DRAFT |

Validate request (Bean Validation + service): name 1–120; startsAt < endsAt; themeColor `^#[0-9A-Fa-f]{6}$` hoặc null; badgeText ≤ 40, bannerTitle ≤ 160, bannerSubtitle ≤ 300, bannerImageUrl ≤ 2048; item: product tồn tại & active, `0 < salePrice < product.price`, `quota ≥ 1`, `1 ≤ perCustomerLimit ≤ quota`, không trùng product. Cảnh báo (không chặn) khi quota > tồn kho: trả trong response `warnings`.
Ghi audit nếu project có audit log cho admin (xem `AuditPage`/`AdminService`).
Test: integration test cho tạo → publish → trùng giờ 409 → end → không còn trên `/current`; quyền: staff thiếu `FLASH_SALE_MANAGE` → 403.

**Frontend** – route `/admin/flash-sales`, `/admin/flash-sales/new`, `/admin/flash-sales/:id` trong `app/router.jsx` (nhóm `<Route path="admin" ...>`), mục menu "Flash sale" trong `components/layout/AdminLayout/AdminLayout.jsx` chỉ hiện khi `canManage` (mẫu `useCrmAccess`). API trong `api/adminApi.js` hoặc file mới `api/adminFlashSaleApi.js`; hooks React Query.
- **Danh sách**: tab lọc trạng thái, cột tên / trạng thái (LIVE có đếm ngược) / thời gian / đã bán (thanh) / doanh thu.
- **Trình tạo/sửa (chỉ DRAFT)**: khối A thông tin + thời gian (input datetime-local giờ VN, cảnh báo trùng giờ); khối B giao diện (badge, màu có vài mẫu + hex, tiêu đề, mô tả, URL ảnh) với **xem trước dùng lại `FlashSaleStrip`-style và `FlashSaleBanner`** (truyền object sale giả); khối C bảng sản phẩm (hộp thoại tìm theo tên/SKU, lọc danh mục, chọn nhiều; nhập giá sale **hoặc** % giảm – ô kia tự tính; quota; limit; "áp nhanh" cho dòng đã chọn; lỗi chặn đỏ, cảnh báo vàng); khối D thanh thao tác dính đáy: Xóa nháp / Lưu nháp / Công bố (modal xác nhận tóm tắt).
- **Xem chiến dịch đã công bố (chỉ đọc)**: tổng đã bán/doanh thu/số đơn; bảng từng sản phẩm (sold, đang giữ, doanh thu); nút Kết thúc sớm / Hủy có xác nhận.
Sau khi publish/end/cancel: invalidate `["flash-sale"]`, `["products"]`.

### P4 – Giá sale ở Combo, PC Builder, email CRM (~0,5 ngày)
- `ComboService.toResponse` và `PCBuildService.toResponse`: dùng `PricingService.flashSales(...)` (hiển thị, không gắn khách) để mỗi item có giá hiển thị = sale nếu đang áp, thêm `originalPrice`, `flashSale`; `total` theo giá đó. Thêm `PricingService` vào constructor → **sửa các test tạo service trực tiếp** (`ComboServiceTest`, `PCBuildServiceTest`; dùng `new PricingService(mock(FlashSaleItemRepository.class))`). Giỏ hàng/checkout đã đúng sẵn.
- Frontend builder/combo: hiển thị giá sale + gạch giá gốc (dùng `displayPrice` hoặc trường mới), các file: `features/builder/...` (BuilderSlot, ComponentSelector, BuildReviewPage, SavedBuildsPage), `features/prebuilt/...`.
- Email CRM (`CampaignService` dòng ~334, ~406: dùng `p.getPrice()`): dùng giá hiệu lực tại thời điểm tạo email; nếu đang sale thêm dòng "Flash sale đến HH:mm dd/MM". Kiểm tra template trong `resources/templates`. Không để flash sale kích hoạt trigger "giảm giá" (`ProductChangedEvent` chỉ bắn khi sửa `products.price` – giữ nguyên).
- AI Builder **không đổi**.

### P5 – Redis 
- Compose: service `redis:7-alpine` (`--save "" --appendonly no`, healthcheck `redis-cli ping`), backend `depends_on` healthy, env `REDIS_HOST=redis`. `pom.xml`: `spring-boot-starter-data-redis`; properties `spring.data.redis.host=${REDIS_HOST:localhost}`, timeout ~200ms.
- **Cache** (`FlashSaleCache`): `flash:current` (chiến dịch + sản phẩm) và `flash:prices` (productId → itemId, salePrice, limit), TTL 10s, **xóa ngay** khi publish/end/cancel. Khi đọc vẫn so `now` với `endsAt`.
- **Cổng chặn** (`FlashSaleGate` + `resources/redis/flash_reserve.lua`, `flash_release.lua`): một script nguyên tử cho cả đơn: với mỗi dòng sale kiểm `remaining ≥ q` và `buyers[customer] + q ≤ limit`; đạt hết mới `DECRBY`/`HINCRBY`. Gọi trong `OrderService.place` **trước** khi khóa DB; thất bại → 409 ngay; Redis lỗi → bỏ qua cổng (DB vẫn kiểm). Trả suất qua `TransactionSynchronization.afterCompletion` khi rollback; khi `decideCancellation` duyệt hủy; khi `SepayExpiryJob` hủy đơn (sau commit).
- **Job đồng bộ 30s** (`FlashSaleSyncJob`, chạy ở backend có job): `remaining = quota − sumUsed`, dựng lại `buyers` từ DB; nạp sẵn lúc publish/bắt đầu.
- Mọi lệnh Redis bọc try/catch + log warn; web không được sập vì Redis. Test: cổng đúng/sai, rollback trả suất, Redis tắt vẫn checkout đúng.

### P6 – k6 cho flash sale 
- Script seed riêng tạo N tài khoản khách test (không đụng dữ liệu demo), `loadtest/flash-sale.js`: 500 VU cùng mua 1 sản phẩm quota 20 (login → thêm giỏ → checkout COD với `confirmedTotal` = giá sale).
- Đo 2 lần (tắt/bật Redis): **số đơn thành công phải đúng 20**, p95 request bị từ chối, CPU Postgres (`docker stats`). Ghi kết quả vào `loadtest/README.md` như phần đo trước.

### P7 – (tùy chọn) trigger CRM `FLASH_SALE`
Khi publish: tạo `marketing_campaigns` chờ duyệt cho khách đang theo dõi/quan tâm sản phẩm trong chiến dịch. Cần script SQL sửa `CHECK trigger_type` (thêm `'FLASH_SALE'`) và ràng buộc `product_id`. Dùng lại luồng `CampaignService` (giới hạn tần suất, hủy đăng ký). Chỉ làm nếu còn thời gian.

### P8 – CI/CD 
- `.github/workflows/ci.yml` (push + PR): job backend với service `postgres:17` (nạp `backend/db/init/*.sql` theo thứ tự bằng `psql`) và `redis:7` (nếu đã có P5), env `DB_URL`, `DB_USERNAME=smartpc`, `DB_PASSWORD`, `JWT_SECRET` (Base64 ≥ 32 byte), chạy `./mvnw -B test`; job frontend `npm ci` + `CI=true npm run build` + `CI=true npm test -- --watchAll=false`; job `docker compose build`.
- CD: khi push `main`, build & push image backend/frontend lên `ghcr.io/<owner>/...` (`permissions: packages: write`, login bằng `GITHUB_TOKEN`).
- Commit cuối PR body kèm dòng attribution theo yêu cầu của người dùng.

## 4. Cách chạy & kiểm tra

```sh
# Hệ thống
docker compose up -d --build --wait
# Áp script SQL mới vào DB đang chạy (bash)
docker compose exec -T database psql -U smartpc -d smart_pc_builder -v ON_ERROR_STOP=1 < backend/db/init/0NN_xxx.sql

# Test backend (test integration cần DB đang chạy + biến môi trường)
cd backend
DB_PASSWORD=smartpc_local_password \
JWT_SECRET=bG9jYWwtZGV2ZWxvcG1lbnQtc2VjcmV0LWNoYW5nZS1tZS0zMi1ieXRlcy1taW5pbXVt \
./mvnw -B test          # hiện 108 test pass sau P1

# Frontend
cd frontend && CI=true npm run build && CI=true npm test -- --watchAll=false   # 32 test pass

# Build lại sau khi sửa
docker compose up -d --build --wait backend1 backend2 backend3   # backend
docker compose up -d --build --wait frontend                     # frontend
```

Tài khoản demo: `customer@smartpc.vn / Customer@123`, `admin@smartpc.vn / Admin@123` (OWNER, đã có `FLASH_SALE_MANAGE`). Đừng để lại dữ liệu thử trên tài khoản demo (xóa món đã thêm vào giỏ, không đặt đơn thật).

Lưu ý môi trường Windows: Git `core.autocrlf=true` (cảnh báo LF/CRLF là bình thường). Khi sửa file bằng script Python, đọc/ghi UTF-8.

## 5. Checklist để Claude rà lại sau mỗi giai đoạn

- [ ] Script SQL mới chạy 2 lần liên tiếp không lỗi; đã áp vào DB đang chạy.
- [ ] Không có chỗ nào sửa `products.price` vì flash sale; mọi giá bán đi qua `PricingService`.
- [ ] Checkout vẫn báo giá **sau** khi khóa khách + sản phẩm; không bán vượt `quota`, không vượt `per_customer_limit` (có test).
- [ ] Endpoint admin đều gọi `access.require(..., FLASH_SALE_MANAGE)`; có test 403.
- [ ] Chiến dịch PUBLISHED không sửa được giá/sản phẩm; publish trùng giờ → 409 rõ ràng.
- [ ] Hết giờ / kết thúc sớm: `/current` 204, sản phẩm không còn `flashSale`, giỏ về giá thường (test sẵn có `endedCampaignFallsBackToRegularPriceEverywhere` vẫn pass).
- [ ] `./mvnw -B test` pass toàn bộ (kể cả test cũ); `CI=true npm run build` không cảnh báo; test frontend pass.
- [ ] README cập nhật (mục "Flash sale", áp script mới, Redis nếu có).
- [ ] Mỗi giai đoạn một commit trên `feat/flash-sale`, message tiếng Việt kiểu `feat(flash-sale): P3 ...`, kết thúc bằng dòng `Co-Authored-By` theo cấu hình của người dùng.
