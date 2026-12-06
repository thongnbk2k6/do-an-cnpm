# CRM: tracking, điểm quan tâm và email marketing

Tài liệu này mô tả phân hệ CRM đã triển khai trên nhánh `feat/crm`: hệ thống ghi lại hành vi xem sản phẩm, tính mức độ quan tâm của từng khách, rồi dùng dữ liệu đó để gửi email thông báo và email gợi ý. **Mọi email marketing đều do nhân viên bấm gửi**; hệ thống chỉ phát hiện điều kiện và chuẩn bị danh sách.

Mục lục: [Phạm vi](#1-phạm-vi) · [Kiến trúc](#2-kiến-trúc) · [Phân quyền](#3-phân-quyền) · [Tracking](#4-tracking-hành-vi) · [Điểm quan tâm và vòng đời](#5-điểm-quan-tâm-và-vòng-đời-khách) · [Theo dõi sản phẩm](#6-theo-dõi-sản-phẩm-và-thông-báo) · [Chiến dịch gợi ý](#7-chiến-dịch-email-gợi-ý) · [Hàng đợi email](#8-hàng-đợi-email) · [Dashboard](#9-dashboard) · [Database](#10-database) · [API](#11-api) · [Cấu hình](#12-cấu-hình) · [Demo](#13-kịch-bản-demo) · [Giới hạn](#14-giới-hạn-đã-biết)

## 1. Phạm vi

| Có | Không có (cố ý bỏ khỏi phạm vi đồ án) |
|---|---|
| Tracking xem sản phẩm, có xin đồng ý cookie | Pipeline bán hàng B2B (deal, báo giá) |
| Điểm quan tâm theo khách × sản phẩm, giảm dần theo thời gian | Hệ thống ticket chăm sóc khách hàng |
| Giai đoạn vòng đời khách, giao khách cho nhân viên | Gửi email tự động không qua người duyệt |
| Danh sách theo dõi sản phẩm + thông báo giảm giá / có hàng / đổi thông tin | Bảng khuyến mãi riêng ("khuyến mãi" = giảm giá sản phẩm) |
| Chiến dịch email gợi ý (3 trigger), bộ lọc chặn, hủy đăng ký 1 chạm | Email qua nhà cung cấp thật (dev/demo dùng Mailpit) |
| Dashboard CRM 6 khối | |

## 2. Kiến trúc

Theo kiến trúc phân tầng chung của backend: `controller` → `service` → `repository` / `entity`. Các phần CRM liên lạc với phần còn lại của hệ thống bằng hai cách:

- **Controller gọi sau khi nghiệp vụ chính xong** (vd `CartController` ghi event `ADD_TO_CART` sau khi `CartService` đã lưu giỏ). Lỗi tracking không làm hỏng thao tác của khách (`CrmEventTracker` nuốt lỗi).
- **Sự kiện Spring sau commit**: `ProductService` / `AdminService` phát `ProductChangedEvent`; `ProductNoticeService` và `CampaignService` nghe bằng `@TransactionalEventListener(AFTER_COMMIT)` trong transaction riêng (`REQUIRES_NEW`). Admin luôn lưu được sản phẩm, kể cả khi phần CRM lỗi.

```mermaid
flowchart LR
    subgraph Khách
        V[Xem sản phẩm] --> T
        C[Thêm giỏ / build] --> T
        W[Bấm Theo dõi] --> T
    end
    T[TrackingService<br/>crm_events] --> I[InterestService<br/>customer_product_interest]
    T --> P[CrmProfileService<br/>crm_profiles]
    I --> P
    A[Admin sửa giá / tồn / thông tin] -- ProductChangedEvent --> N[ProductNoticeService<br/>product_notices]
    A -- ProductChangedEvent --> G[CampaignService<br/>marketing_campaigns]
    J[MarketingJob 9h] --> G
    I --> G
    N -- staff bấm gửi --> O[(email_outbox)]
    G -- staff bấm gửi --> O
    O --> D[EmailDispatchJob 30s] --> M[SMTP / Mailpit]
```

| Thành phần | File chính |
|---|---|
| Tracking | `TrackingService`, `CrmEventTracker`, `TrackingController` |
| Điểm quan tâm | `InterestService`, `CustomerProductInterestRepository` |
| Hồ sơ, vòng đời, giao khách | `CrmProfileService`, `CrmNightlyJob`, `CrmInsightController` |
| Theo dõi sản phẩm | `WatchService`, `WatchController` |
| Thông báo sản phẩm | `ProductNoticeService`, `CrmNoticeController` |
| Chiến dịch gợi ý | `CampaignService`, `RecommendationEngine`, `MarketingJob`, `CrmCampaignController` |
| Hủy đăng ký | `UnsubscribeTokens`, `UnsubscribeController` |
| Hàng đợi email | `EmailOutboxService`, `EmailDispatchJob`, `EmailOutboxProcessor`, `EmailRenderer`, `EmailSender` |
| Dashboard | `CrmDashboardService`, `CrmDashboardRepository` |
| Frontend | `frontend/src/features/crm/` (pages, hooks, components), `frontend/src/api/crmApi.js`, `trackingApi.js`, `watchApi.js` |

## 3. Phân quyền

| Ai | Được làm gì | Kiểm tra ở đâu |
|---|---|---|
| Khách chưa đăng nhập | Gửi event xem sản phẩm (chỉ khi đã đồng ý cookie) | `SecurityConfig` permitAll `POST /tracking/events` |
| Khách hàng (`ROLE_CUSTOMER`) | Theo dõi sản phẩm, bật/tắt nhận email gợi ý, gắn lịch sử ẩn danh vào tài khoản | `SecurityConfig` |
| Người có link hủy đăng ký | Tắt nhận email gợi ý của đúng khách đó | Token HMAC, không cần đăng nhập |
| Nhân viên có quyền `CRM_MARKETING` | Xem mọi màn hình CRM, giao khách, gửi / bỏ qua thông báo và chiến dịch | `StaffAccess.require(staffId, CRM_MARKETING)` trong từng controller → 403 |

Migration `012_crm_permissions.sql` cấp `CRM_MARKETING` cho mọi tài khoản `OWNER`. Nhân viên `STAFF` được cấp riêng qua bảng `staff_permissions`. Frontend gọi `GET /admin/crm/access` (không ném 403) để ẩn/hiện menu CRM.

## 4. Tracking hành vi

**Đồng ý cookie.** Banner (`ConsentBanner`) hỏi khách lần đầu. Chỉ khi khách đồng ý, frontend mới tạo `anonymousId` (UUID, lưu `localStorage`) và gắn header `X-Anonymous-Id` vào mọi request. Không đồng ý = không có header = backend không ghi gì.

| Event | Ai ghi | Điều kiện | Điểm |
|---|---|---|---|
| `VIEWED` | Frontend (`POST /tracking/events`) | Mở trang chi tiết sản phẩm | 1 |
| `ENGAGED` | Frontend | Xem **chủ động** ≥ 45 giây (dừng đếm khi tab ẩn hoặc không thao tác 60 giây) | 3 |
| `ADD_TO_CART` | Backend, sau khi thêm giỏ thành công | — | 5 |
| `ADD_TO_BUILD` | Backend, sau khi chọn linh kiện vào build | — | 5 |
| `WATCH` | Backend, khi khách bắt đầu theo dõi sản phẩm | — | 10 |

- **Chống trùng:** cùng trình duyệt + sản phẩm + loại event trong 30 phút chỉ ghi một lần.
- Frontend chỉ được gửi `VIEWED` và `ENGAGED`; các loại khác chỉ backend ghi, để khách không tự cộng điểm.
- **Gộp khi đăng nhập:** `AuthContext.login` gọi `POST /tracking/identify`. Backend cộng điểm của các event ẩn danh của trình duyệt đó vào tài khoản (event cũ được giảm điểm như thể job đêm đã chạy: `điểm × 0.9^số ngày`), rồi gắn `customer_id` cho các event.
- **Popup:** sau 45 giây xem chủ động, tối đa 1 lần mỗi phiên. Khách chưa đăng nhập → mời đăng nhập; đã đăng nhập → mời theo dõi sản phẩm (kèm ô đồng ý nhận email gợi ý, mặc định không tích).

## 5. Điểm quan tâm và vòng đời khách

**Điểm quan tâm** (`customer_product_interest`): mỗi event của khách đã đăng nhập cộng điểm vào cặp (khách, sản phẩm) bằng một câu `INSERT … ON CONFLICT DO UPDATE` (an toàn khi nhiều request cùng lúc). Mỗi đêm 2h (`CrmNightlyJob`): nhân toàn bộ điểm với 0.9 và xoá dòng < 0.5. Nhờ vậy sở thích cũ tự phai nếu khách không quay lại.

**Giai đoạn vòng đời** (`CrmProfileService.stageFor`, chạy khi có hoạt động và mỗi đêm). "Đơn đã mua" = đơn `DELIVERED` hoặc `COMPLETED`.

```mermaid
flowchart TD
    S{Có đơn đã mua?} -- Có --> R{Hoạt động / mua gần nhất<br/>cách đây > 90 ngày?}
    R -- Có --> AT[AT_RISK<br/>Có nguy cơ rời bỏ]
    R -- Không --> Q{≥ 2 đơn?}
    Q -- Có --> RE[REPEAT<br/>Khách quen]
    Q -- Không --> CU[CUSTOMER<br/>Khách hàng]
    S -- Không --> E{Tổng điểm quan tâm ≥ 15?}
    E -- Có --> EN[ENGAGED<br/>Lead nóng]
    E -- Không --> LE[LEAD]
```

**Giao khách cho nhân viên:** màn hình hồ sơ 360° có ô chọn nhân viên phụ trách (`PATCH /admin/crm/customers/{id}/assignee`). Trang tổng quan cảnh báo khi có lead nóng chưa ai phụ trách; danh sách khách lọc được theo "của tôi".

## 6. Theo dõi sản phẩm và thông báo

**Danh sách theo dõi** (`product_watches`) là danh sách "cứng": chỉ đổi khi khách tự bấm bỏ theo dõi (ghi `unwatched_at`, không xoá dòng), không giảm dần như điểm quan tâm. Lưu `watched_price` = giá lúc bắt đầu theo dõi. Theo dõi một sản phẩm = đồng ý nhận thông báo **của sản phẩm đó**, không cần opt-in marketing.

**Hệ thống tạo đề xuất, nhân viên quyết định gửi:**

| Loại | Điều kiện tạo đề xuất | Hệ thống tự bỏ qua khi |
|---|---|---|
| `PRICE_DROP` | Giá mới thấp hơn giá cũ **và** có ít nhất một người theo dõi với giá mới ≤ `watched_price × (1 − 5%)` | Giá tăng lại, không còn ai đạt ngưỡng 5% |
| `RESTOCK` | Tồn kho từ 0 lên > 0, có người theo dõi | Hết hàng lại trước khi gửi |
| `INFO_UPDATE` | Đổi tên / mô tả / thông số, có người theo dõi | — |

- Mỗi sản phẩm + loại chỉ có **một đề xuất đang chờ** (unique partial index); thay đổi mới được gộp vào đề xuất đó.
- Bấm **"Gửi cho tất cả N người theo dõi"** (`POST /admin/crm/notices/{id}/send`): khoá dòng (hai người bấm cùng lúc chỉ một người gửi), xếp email cho toàn bộ người đang theo dõi, ghi `product_notice_deliveries` và `audit_logs` (`PRODUCT_NOTICE_SENT`). Khoá chống trùng email: `notice:{id}:{khách}`.
- Thông báo theo dõi **không tính** vào giới hạn tần suất của email gợi ý.

## 7. Chiến dịch email gợi ý

Chỉ gửi cho khách đã **opt-in** (`crm_profiles.marketing_opt_in`). Hệ thống gom khách đủ điều kiện thành **chiến dịch**; nhân viên xem danh sách, xem trước email rồi bấm gửi một lần.

| Trigger | Khi nào quét | Ứng viên | Nội dung email |
|---|---|---|---|
| `PRICE_DROP_INTEREST` | Ngay khi admin giảm giá ≥ 5% | Khách có điểm quan tâm ≥ 5 với sản phẩm và **chưa theo dõi** nó (người theo dõi đã có thông báo ở mục 6) | Sản phẩm, giá cũ gạch ngang, % giảm |
| `ABANDONED_CART` | 9h sáng hoặc nút "Quét ngay" | Giỏ hàng không thêm sản phẩm mới quá 24 giờ (`cart_items.added_at`) | Các sản phẩm trong giỏ + nút "Xem giỏ hàng" |
| `ENGAGED_DIGEST` | 9h sáng hoặc nút "Quét ngay" | Khách giai đoạn `ENGAGED`, chưa có đơn đã mua | Top 3 sản phẩm quan tâm nhất còn hàng |

**Bộ lọc chặn** (`RecommendationEngine`), kiểm tra theo thứ tự; bị chặn thì ghi lý do để nhân viên thấy:

1. `NOT_OPTED_IN` – chưa đồng ý nhận email hoặc đã hủy đăng ký.
2. `ALREADY_SENT` – đã có email cùng khoá chống trùng (`rec:drop:{sp}:{giá}:{khách}`, `rec:cart:{khách}:{lần thêm giỏ cuối}`, `rec:digest:{khách}:{tuần ISO}`).
3. `NO_PRODUCTS` – bỏ sản phẩm hết hàng, ngừng bán, đã mua (đơn chưa huỷ / hoàn); không còn sản phẩm nào. *Ngoại lệ:* giỏ hàng bỏ quên không lọc "đã mua" vì khách tự cho lại vào giỏ nghĩa là muốn mua thêm.
4. `FREQUENCY_CAP` – đã nhận ≥ 1 email gợi ý trong 48 giờ hoặc ≥ 2 trong 7 ngày. Email tổng hợp lead nóng chặt hơn: chỉ gửi khi cả tuần chưa nhận email gợi ý nào.

```mermaid
sequenceDiagram
    actor Admin
    participant PS as ProductService
    participant CS as CampaignService
    participant RE as RecommendationEngine
    actor Staff
    participant OB as email_outbox
    Admin->>PS: Giảm giá Ryzen 5 5600 −10%
    PS-->>CS: ProductChangedEvent (sau commit)
    CS->>RE: Ứng viên = khách điểm ≥ 5, chưa theo dõi
    RE-->>CS: Đủ điều kiện / bị chặn + lý do
    CS->>CS: Tạo / cập nhật chiến dịch PENDING_APPROVAL<br/>(chỉ khi có ≥ 1 khách đủ điều kiện)
    Staff->>CS: Xem trước, bấm "Gửi cho tất cả N khách"
    CS->>RE: Kiểm tra lại từng khách (opt-in, đã mua, tần suất)
    CS->>OB: Xếp email (kind RECOMMENDATION)
    CS->>CS: SENT + audit_logs MARKETING_CAMPAIGN_SENT
```

- Chiến dịch **chỉ được tạo khi có ít nhất một khách đủ điều kiện**. Lần quét sau ghi lại danh sách khách của chiến dịch đang chờ; nếu không còn ai đủ điều kiện thì hệ thống tự bỏ qua.
- Lúc bấm gửi, bộ lọc chạy lại (khách có thể vừa hủy đăng ký / vừa mua). Nếu không còn ai: chiến dịch bị hệ thống bỏ qua, audit ghi `MARKETING_CAMPAIGN_SEND_EMPTY`.

**Hủy đăng ký 1 chạm.** Mỗi email gợi ý có link `/unsubscribe?token=…`. Token = `base64url(customerId).base64url(HMAC-SHA256(secret, "marketing-unsubscribe:" + customerId))`, so sánh thời gian hằng số, không hết hạn. Trang frontend gọi `POST /marketing/unsubscribe?token=…` khi mở (trình quét link của hộp thư không chạy JavaScript nên không vô tình hủy giúp khách; `GET` không có tác dụng). Email cũng có header `List-Unsubscribe` + `List-Unsubscribe-Post: List-Unsubscribe=One-Click` (RFC 8058) để Gmail / Yahoo hiện nút hủy riêng. Căn cứ: Nghị định 13/2023/NĐ-CP về bảo vệ dữ liệu cá nhân và yêu cầu với người gửi email hàng loạt của Gmail / Yahoo (2024).

## 8. Hàng đợi email

Không nơi nào gửi email trực tiếp: mọi email được ghi vào `email_outbox` trong cùng transaction với nghiệp vụ (outbox pattern), rồi `EmailDispatchJob` (30 giây / lần, 50 email / lượt) gửi.

```mermaid
stateDiagram-v2
    [*] --> PENDING: enqueue()
    PENDING --> SENT: gửi thành công
    PENDING --> PENDING: lỗi, còn lượt<br/>(thử lại sau 5 phút × số lần)
    PENDING --> FAILED: lỗi lần thứ 3
    PENDING --> SUPPRESSED: bị bộ lọc chặn
    SENT --> [*]
    FAILED --> [*]
```

- Mỗi email xử lý trong transaction riêng, khoá dòng (`PESSIMISTIC_WRITE`) để hai lượt job không gửi trùng.
- `dedupe_key` unique: gọi `enqueue` hai lần cùng khoá chỉ tạo một email.
- Nội dung render bằng Thymeleaf lúc gửi từ `template` + `payload` (JSON): `email/product-notice.html`, `email/recommendation.html`, `email/test.html`.
- Dev/demo: Mailpit (SMTP `localhost:1025`, giao diện http://localhost:8025). Kiểm tra nhanh: `POST /admin/emails/test`.

## 9. Dashboard

Trang **CRM → Tổng quan** (`/admin/crm`), một bộ lọc 7 / 30 / 90 ngày cho cả trang. API: `GET /admin/crm/dashboard?days=30`.

| Khối | Cách tính |
|---|---|
| ① Chỉ số chính | Tổng hồ sơ CRM; số và % khách opt-in; số khách đang theo dõi ≥ 1 sản phẩm (và số lượt theo dõi); số email gợi ý + thông báo `SENT` tạo trong kỳ |
| ② Hành vi theo ngày | Số event mỗi loại mỗi ngày (giờ Việt Nam), ngày không có event = 0. Chỉ gồm trình duyệt đã đồng ý cookie |
| ③ Email marketing | Email tạo trong kỳ, theo loại (`RECOMMENDATION`, `PRODUCT_NOTICE`) × trạng thái |
| ④ Vì sao bị chặn | Số dòng `SUPPRESSED` trong `marketing_campaign_recipients` của kỳ, theo lý do |
| ⑤ Chuyển đổi sau email | Với mỗi email `SENT` trong kỳ: trong 7 ngày sau đó khách có event bất kỳ / có `ADD_TO_CART` / có đơn chưa huỷ không |
| ⑥ Sản phẩm được theo dõi nhiều | Số người đang theo dõi, giá hiện tại, giá cao nhất lúc khách bắt đầu theo dõi, tồn kho (trạng thái hiện tại, không theo kỳ) |

Lưu ý khi đọc số liệu:

- Khối ⑤ đếm **theo email**, và tính hoạt động trên **bất kỳ sản phẩm nào**. Đây là "khách có quay lại sau email không", không phải "email bán được đúng sản phẩm đó" (không có link tracking trong email).
- Khối ④ phản ánh **lần quét gần nhất** của mỗi chiến dịch, vì mỗi lần quét lại ghi đè danh sách khách của chiến dịch đang chờ.

Biểu đồ đường vẽ bằng SVG thuần (`components/charts/LineChart.jsx`): một trục y, 4 màu theo thứ tự cố định (đã kiểm tra mù màu), chú thích + nhãn cuối đường + tooltip, và nút "Xem dạng bảng".

## 10. Database

Migration trong `backend/db/init/`, viết để chạy lại không lỗi. Database đang có dữ liệu: áp tay theo thứ tự (xem README).

| File | Bảng / thay đổi | Ghi chú |
|---|---|---|
| `012_crm_permissions.sql` | `staff_permissions` | Cấp `CRM_MARKETING` cho mọi OWNER |
| `013_email_outbox.sql` | `email_outbox` | Hàng đợi email; `dedupe_key` unique |
| `014_crm_events.sql` | `crm_events` | `anonymous_id`, `customer_id` (null khi chưa đăng nhập), `product_id`, `event_type`, `dwell_seconds`, `occurred_at` |
| `015_crm_interest_profiles.sql` | `customer_product_interest`, `crm_profiles` | Điểm theo (khách, sản phẩm); hồ sơ 1-1 với `customers`: giai đoạn, opt-in, nhân viên phụ trách, số liệu đơn |
| `016_product_watches_notices.sql` | `product_watches`, `product_notices`, `product_notice_deliveries` | Một đề xuất đang chờ / (sản phẩm, loại) |
| `017_marketing_campaigns.sql` | `marketing_campaigns`, `marketing_campaign_recipients`, cột `cart_items.added_at` | Một chiến dịch đang chờ / (trigger, sản phẩm) |

```mermaid
erDiagram
    customers ||--o| crm_profiles : "có"
    staff |o--o{ crm_profiles : "phụ trách"
    customers ||--o{ crm_events : "tạo (khi đã đăng nhập)"
    products ||--o{ crm_events : "được xem"
    customers ||--o{ customer_product_interest : "quan tâm"
    products ||--o{ customer_product_interest : ""
    customers ||--o{ product_watches : "theo dõi"
    products ||--o{ product_watches : ""
    products ||--o{ product_notices : "thay đổi"
    product_notices ||--o{ product_notice_deliveries : "gửi tới"
    products |o--o{ marketing_campaigns : "giảm giá"
    marketing_campaigns ||--o{ marketing_campaign_recipients : "gồm"
    customers ||--o{ marketing_campaign_recipients : ""
    email_outbox |o--o{ product_notice_deliveries : ""
    email_outbox |o--o{ marketing_campaign_recipients : ""
```

## 11. API

Base path `/api/v1`. Chi tiết request/response: `docs/openapi.yaml` (tag `crm`) và mục 17 của `docs/api-design.md`.

| Method | Endpoint | Truy cập | Chức năng |
|---|---|---|---|
| GET | `/tracking/config` | Công khai | Ngưỡng "xem kỹ" (giây) cho frontend |
| POST | `/tracking/events` | Công khai, cần `X-Anonymous-Id` | Ghi `VIEWED` / `ENGAGED` |
| POST | `/tracking/identify` | Khách hàng | Gộp lịch sử ẩn danh vào tài khoản |
| GET | `/watches` | Khách hàng | Danh sách sản phẩm đang theo dõi |
| GET / PUT / DELETE | `/watches/{productId}` | Khách hàng | Trạng thái / theo dõi / bỏ theo dõi |
| GET / PUT | `/me/marketing` | Khách hàng | Xem / đổi lựa chọn nhận email gợi ý |
| POST | `/marketing/unsubscribe?token=` | Token HMAC | Hủy nhận email gợi ý 1 chạm |
| GET | `/admin/crm/access` | Staff | Có quyền CRM không (không ném 403) |
| GET | `/admin/crm/overview` | CRM_MARKETING | Phễu vòng đời + số việc đang chờ |
| GET | `/admin/crm/dashboard?days=` | CRM_MARKETING | 6 khối dashboard |
| GET | `/admin/crm/top-products?days=&limit=` | CRM_MARKETING | Sản phẩm được quan tâm nhiều nhất |
| GET | `/admin/crm/customers?stage=&assignee=&q=&page=&size=` | CRM_MARKETING | Danh sách khách |
| GET | `/admin/crm/customers/{id}` | CRM_MARKETING | Hồ sơ 360° |
| GET | `/admin/crm/customers/{id}/activity` | CRM_MARKETING | Dòng thời gian hành vi |
| GET | `/admin/crm/customers/{id}/emails` | CRM_MARKETING | Email marketing khách đã nhận |
| PATCH | `/admin/crm/customers/{id}/assignee` | CRM_MARKETING | Giao / bỏ giao nhân viên |
| GET | `/admin/crm/staff` | CRM_MARKETING | Danh sách nhân viên để giao |
| POST | `/admin/crm/profiles/refresh` | CRM_MARKETING | Tính lại giai đoạn mọi khách ngay |
| GET | `/admin/crm/notices?status=` | CRM_MARKETING | Đề xuất thông báo sản phẩm |
| POST | `/admin/crm/notices/{id}/preview` | CRM_MARKETING | HTML email xem trước |
| POST | `/admin/crm/notices/{id}/send` | CRM_MARKETING | Gửi cho mọi người theo dõi |
| POST | `/admin/crm/notices/{id}/dismiss` | CRM_MARKETING | Bỏ qua đề xuất |
| GET | `/admin/crm/campaigns?status=` | CRM_MARKETING | Chiến dịch gợi ý |
| POST | `/admin/crm/campaigns/generate` | CRM_MARKETING | Quét ngay |
| GET | `/admin/crm/campaigns/{id}` | CRM_MARKETING | Chiến dịch + từng khách (lý do bị chặn) |
| POST | `/admin/crm/campaigns/{id}/preview` | CRM_MARKETING | HTML email xem trước |
| POST | `/admin/crm/campaigns/{id}/send` | CRM_MARKETING | Gửi cho mọi khách đủ điều kiện |
| POST | `/admin/crm/campaigns/{id}/dismiss` | CRM_MARKETING | Bỏ qua chiến dịch |
| POST | `/admin/emails/test` | CRM_MARKETING | Gửi email thử qua hàng đợi |

Màn hình frontend: `/admin/crm` (tổng quan + dashboard), `/admin/crm/customers`, `/admin/crm/customers/:id` (360°), `/admin/crm/notices`, `/admin/crm/campaigns`; phía khách: `/account/watches` (theo dõi + bật/tắt email), `/unsubscribe`.

## 12. Cấu hình

Trong `backend/src/main/resources/application.properties`; giá trị thời gian dạng ISO-8601 (`PT45S`, `PT24H`, `P7D`). Để demo nhanh có thể ghi đè khi chạy, vd `--app.tracking.engaged-after=PT10S --app.marketing.abandoned-cart-after=PT1M`.

| Khoá | Mặc định | Ý nghĩa |
|---|---|---|
| `app.tracking.engaged-after` | `PT45S` | Thời gian xem chủ động để tính "xem kỹ" và hiện popup |
| `app.tracking.dedupe-window` | `PT30M` | Cửa sổ chống ghi trùng event |
| `app.crm.decay-factor` / `min-score` | `0.9` / `0.5` | Hệ số giảm điểm mỗi đêm / điểm tối thiểu giữ lại |
| `app.crm.engaged-threshold` | `15` | Tổng điểm để thành lead nóng |
| `app.crm.at-risk-after` | `P90D` | Không hoạt động bao lâu thì "có nguy cơ rời bỏ" |
| `app.crm.nightly-cron` | `0 0 2 * * *` | Job giảm điểm + tính lại giai đoạn |
| `app.crm.zone` | `Asia/Ho_Chi_Minh` | Múi giờ của các job và dashboard |
| `app.crm.price-drop-percent` | `5` | Ngưỡng % giảm giá (thông báo + chiến dịch) |
| `app.crm.conversion-window-days` | `7` | Cửa sổ "chuyển đổi sau email" của dashboard |
| `app.marketing.scan-cron` | `0 0 9 * * *` | Quét giỏ hàng bỏ quên + lead nóng |
| `app.marketing.min-interest-score` | `5` | Điểm tối thiểu để nhận gợi ý giảm giá |
| `app.marketing.abandoned-cart-after` | `PT24H` | Giỏ không đổi bao lâu thì coi là bỏ quên |
| `app.marketing.digest-size` | `3` | Số sản phẩm trong email lead nóng |
| `app.marketing.cap-short-window` / `cap-short-max` | `PT48H` / `1` | Giới hạn tần suất ngắn hạn |
| `app.marketing.cap-long-window` / `cap-long-max` | `P7D` / `2` | Giới hạn tần suất dài hạn |
| `app.marketing.unsubscribe-secret` | `UNSUBSCRIBE_SECRET`; không đặt hoặc để rỗng thì dùng `JWT_SECRET` | Khoá ký link hủy đăng ký (≥ 16 ký tự). Đổi khoá = mọi link cũ mất hiệu lực |
| `app.marketing.api-url` | `APP_API_URL`; Docker Compose mặc định `http://localhost:3000` (qua Nginx), chạy backend từ IDE thì `http://localhost:8080` | Địa chỉ API trong header `List-Unsubscribe` |
| `app.mail.public-url` | `APP_PUBLIC_URL` hoặc `http://localhost:3000` | Địa chỉ frontend trong link email |
| `app.mail.from` | `MAIL_FROM` | Địa chỉ người gửi |
| `app.mail.batch-size` / `max-attempts` | `50` / `3` | Số email mỗi lượt job / số lần thử trước khi `FAILED` |

## 13. Kịch bản demo

Chuẩn bị: `docker compose up --build -d` (đã áp đủ migration 012–017), mở http://localhost:3000 và Mailpit http://localhost:8025. Tài khoản `customer@smartpc.vn / Customer@123`, `admin@smartpc.vn / Admin@123`.

1. **Tracking + đồng ý cookie.** Cửa sổ ẩn danh, bấm "Đồng ý" ở banner, mở một sản phẩm và ở lại ~45 giây → popup mời đăng nhập. Đăng nhập bằng tài khoản khách → lịch sử vừa xem được gộp vào tài khoản.
2. **Điểm quan tâm.** Admin → CRM → Danh sách khách → mở khách demo: bảng xếp hạng sản phẩm quan tâm và dòng thời gian hành vi. Thêm sản phẩm vào giỏ ở tab khách → điểm tăng 5, có thể lên "Lead nóng" khi tổng ≥ 15.
3. **Giao khách.** Ở hồ sơ 360°, chọn nhân viên phụ trách; trang tổng quan hết cảnh báo "lead nóng chưa có người phụ trách".
4. **Theo dõi + thông báo.** Tab khách: bấm 🔔 "Theo dõi" một sản phẩm và tích "nhận email gợi ý". Tab admin: giảm giá sản phẩm đó ≥ 5% → CRM → Thông báo sản phẩm có đề xuất → xem trước, thêm lời nhắn, bấm gửi → email xuất hiện trong Mailpit sau ≤ 30 giây. Tăng giá lại trước khi gửi để thấy hệ thống tự bỏ qua.
5. **Chiến dịch gợi ý.** CRM → Chiến dịch gợi ý → "Quét ngay" (chạy backend với `abandoned-cart-after=PT1M` để không phải chờ 24 giờ) → mở chiến dịch giỏ hàng: danh sách khách, lý do bị chặn, xem trước → "Gửi cho tất cả". Gửi tiếp chiến dịch lead nóng → khách bị chặn vì giới hạn tần suất.
6. **Hủy đăng ký.** Trong Mailpit, mở email gợi ý → bấm "Không muốn nhận email này nữa" → trang xác nhận; hồ sơ 360° chuyển "Chưa đồng ý". Xem tab Headers của email trong Mailpit để thấy `List-Unsubscribe`.
7. **Dashboard.** CRM → Tổng quan: đổi 7 / 30 / 90 ngày, rê chuột trên biểu đồ, bấm "Xem dạng bảng"; khối chuyển đổi tăng khi khách quay lại xem sau khi nhận email.
8. **Log.** Trên màn hình: cột "Trạng thái" của Thông báo sản phẩm / Chiến dịch gợi ý ghi ai gửi, lúc nào, bao nhiêu người. Trong database:

   ```sh
   docker compose exec database psql -U smartpc -d smart_pc_builder -c "select action, resource_type, created_at from audit_logs order by created_at desc limit 10;"
   ```

## 14. Giới hạn đã biết

- Không có link tracking / pixel trong email, nên không đo được tỉ lệ mở email và không gán được đơn hàng cho đúng email (xem lưu ý ở mục 9).
- Trang Audit log của admin chưa có API backend; log CRM (`audit_logs`) hiện chỉ xem được trong database và qua cột "Trạng thái" trên màn hình CRM.
- Chưa có tác vụ nhắc việc cho nhân viên phụ trách (chỉ giao khách và lọc "của tôi").
- `cart_items.added_at` của dòng có từ trước migration 017 nhận thời điểm chạy migration.
- Job quét chạy trong từng instance backend; nếu chạy nhiều instance cần khoá phân tán (ngoài phạm vi đồ án). Unique index "một chiến dịch / đề xuất đang chờ" ngăn tạo trùng nhưng lần quét chạy song song sẽ báo lỗi ở một bên.
- Test tự động: có unit test cho quy tắc giai đoạn vòng đời (`CrmLifecycleStageTest`); các luồng khác mới được kiểm thử thủ công qua API và Mailpit.
