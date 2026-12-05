# API Design

## Trạng thái

Bản thiết kế dự kiến gồm **82 endpoint**, chưa triển khai nghiệp vụ (**0/82**). Method và URL là đề xuất của nhóm thiết kế, không phải danh sách có sẵn trong đề. `openapi.yaml` hiện là inventory có thể parse, **chưa hoàn chỉnh** request/response DTO, success status, ví dụ và lỗi từng operation. Không dùng file này để sinh client production trước khi chốt schema.

## Nhóm chức năng

Xác thực; Hồ sơ và địa chỉ; Tra cứu sản phẩm; PC Builder; Gợi ý AI; Giỏ hàng; Checkout và thanh toán; Đơn hàng khách hàng; Quản trị sản phẩm và tồn kho; Quản lý rule tương thích; Khuyến mãi; Xử lý đơn và giao hàng; Quản trị người dùng; Báo cáo; Audit log; Callback tích hợp; CRM (bổ sung).

## Quy ước

- Base path dự kiến `/api/v1`; JSON; quy ước field camelCase.
- Bearer token theo model AuthTokens; cách mã hóa, lưu token, refresh và guest session cần chốt.
- API quản trị kiểm tra permission; API cá nhân kiểm tra ownership.
- Provider callback xác minh theo hợp đồng provider, không sử dụng token khách hàng.
- Lọc/sort/phân trang được gộp vào endpoint danh sách.
- Không expose HTTP cho mọi method domain hoặc việc tính tổng/giữ tồn/gửi notification.
- API-29 được giao CartController trong module commerce, gọi public boundary của pcbuilder.

## 1. Xác thực — 6 endpoint

- **Mục đích:** Đăng ký, đăng nhập và quản lý phiên.
- **Bên gọi và truy cập:** Người dùng; thao tác phiên cần token hợp lệ.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-01 | POST | `/auth/register` | Đăng ký tài khoản |
| API-02 | POST | `/auth/login` | Đăng nhập |
| API-03 | POST | `/auth/refresh` | Làm mới access token |
| API-04 | POST | `/auth/logout` | Đăng xuất và thu hồi phiên |
| API-05 | POST | `/auth/password-reset-requests` | Yêu cầu đặt lại mật khẩu |
| API-06 | POST | `/auth/password-resets` | Đặt lại mật khẩu bằng token |

- **Request/response:** Thông tin đăng ký, credentials hoặc token → tài khoản, token hoặc kết quả thao tác.
- **Xử lý lỗi:** 400 đầu vào sai; 401 xác thực thất bại; 409 trùng tài khoản.
- **Quy tắc:** Không trả password hash; token có hạn và cơ chế thu hồi.
- **Căn cứ:** Task 2, 2.4.6 AuthService.

## 2. Hồ sơ và địa chỉ — 8 endpoint

- **Mục đích:** Quản lý thông tin cá nhân và địa chỉ.
- **Bên gọi và truy cập:** Khách đã đăng nhập; chỉ dữ liệu của mình.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-07 | GET | `/me` | Xem hồ sơ cá nhân |
| API-08 | PATCH | `/me` | Cập nhật hồ sơ |
| API-09 | PUT | `/me/password` | Đổi mật khẩu |
| API-10 | GET | `/me/addresses` | Danh sách địa chỉ |
| API-11 | POST | `/me/addresses` | Thêm địa chỉ |
| API-12 | PATCH | `/me/addresses/{addressId}` | Cập nhật địa chỉ |
| API-13 | DELETE | `/me/addresses/{addressId}` | Xóa địa chỉ |
| API-14 | PUT | `/me/default-address` | Chọn địa chỉ mặc định |

- **Request/response:** Hồ sơ, mật khẩu hoặc địa chỉ → dữ liệu đã cập nhật/kết quả thao tác.
- **Xử lý lỗi:** 400 dữ liệu sai; 401 chưa xác thực; 403/404 truy cập không hợp lệ.
- **Quy tắc:** Kiểm tra quyền sở hữu; tối đa một địa chỉ mặc định.
- **Căn cứ:** Task 2, 2.1.7; 2.4.6 AccountService.

## 3. Tra cứu sản phẩm — 3 endpoint

- **Mục đích:** Tìm kiếm, xem và so sánh linh kiện.
- **Bên gọi và truy cập:** Công khai.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-15 | GET | `/products` | Tìm kiếm, lọc, sắp xếp và phân trang sản phẩm |
| API-16 | GET | `/products/{productId}` | Chi tiết sản phẩm |
| API-17 | GET | `/product-comparisons` | So sánh sản phẩm cùng loại |

- **Request/response:** Từ khóa, bộ lọc, phân trang hoặc IDs → danh sách, chi tiết hoặc bảng so sánh.
- **Xử lý lỗi:** 400 tham số sai; 404 không tìm thấy.
- **Quy tắc:** So sánh cùng loại; dữ liệu thương mại phản ánh catalog hiện tại.
- **Căn cứ:** Task 2, 2.1.2; 2.4.6 CatalogService.

## 4. PC Builder — 12 endpoint

- **Mục đích:** Tạo, chỉnh sửa, lưu và kiểm tra cấu hình.
- **Bên gọi và truy cập:** Chủ cấu hình theo tài khoản hoặc guest session; cần chốt cơ chế phiên.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-18 | POST | `/builds` | Tạo cấu hình nháp |
| API-19 | GET | `/builds` | Danh sách cấu hình của mình |
| API-20 | GET | `/builds/{buildId}` | Xem cấu hình |
| API-21 | PATCH | `/builds/{buildId}` | Cập nhật tên, yêu cầu hoặc trạng thái lưu |
| API-22 | DELETE | `/builds/{buildId}` | Xóa cấu hình |
| API-23 | POST | `/builds/{buildId}/copies` | Sao chép cấu hình |
| API-24 | POST | `/builds/{buildId}/items` | Thêm linh kiện |
| API-25 | PATCH | `/builds/{buildId}/items/{itemId}` | Thay linh kiện hoặc số lượng |
| API-26 | DELETE | `/builds/{buildId}/items/{itemId}` | Xóa linh kiện |
| API-27 | GET | `/builds/{buildId}/items/{itemId}/alternatives` | Tìm linh kiện thay thế |
| API-28 | POST | `/builds/{buildId}/validations` | Kiểm tra cấu hình |
| API-29 | POST | `/cart/builds` | Đưa các linh kiện cần mua của build vào giỏ |

- **Request/response:** Linh kiện, số lượng, ngân sách, mục đích → cấu hình, tổng tiền, kết quả kiểm tra.
- **Xử lý lỗi:** 400 dữ liệu sai; 403/404 lỗi truy cập; 409 xung đột phiên bản/trạng thái.
- **Quy tắc:** Kiểm tra đầy đủ và tương thích ở server; không đưa linh kiện đã sở hữu vào giỏ.
- **Căn cứ:** Task 2, 2.1.3; 2.1.7; 2.4.3 BuildService.

## 5. Gợi ý AI — 5 endpoint

- **Mục đích:** Chuyển nhu cầu thành đề xuất cấu hình.
- **Bên gọi và truy cập:** Chủ yêu cầu theo tài khoản hoặc guest session.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-30 | POST | `/recommendation-requests` | Tạo yêu cầu từ prompt hoặc form |
| API-31 | GET | `/recommendation-requests/{requestId}` | Xem trạng thái và kết quả |
| API-32 | POST | `/recommendation-requests/{requestId}/confirmations` | Xác nhận ràng buộc đã trích xuất |
| API-33 | POST | `/recommendation-requests/{requestId}/refinements` | Tinh chỉnh yêu cầu |
| API-34 | POST | `/recommendation-requests/{requestId}/guided-fallback` | Chuyển sang hướng dẫn thủ công |

- **Request/response:** Mô tả, ngân sách và ưu tiên → ràng buộc, trạng thái, cấu hình và giải thích.
- **Xử lý lỗi:** 400 đầu vào sai; 409 sai trạng thái; trạng thái thất bại/timeout khi AI lỗi.
- **Quy tắc:** Xác nhận constraints; catalog grounding; kiểm tra deterministic; timeout có fallback.
- **Căn cứ:** Task 2, 2.1.4; 2.4.3 RecommendationService.

## 6. Giỏ hàng — 8 endpoint

- **Mục đích:** Quản lý sản phẩm chuẩn bị mua.
- **Bên gọi và truy cập:** Chủ giỏ theo phiên hoặc tài khoản.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-35 | GET | `/cart` | Xem và tái kiểm tra giỏ |
| API-36 | POST | `/cart/items` | Thêm sản phẩm |
| API-37 | PATCH | `/cart/items/{itemId}` | Đổi số lượng |
| API-38 | DELETE | `/cart/items/{itemId}` | Xóa một mục |
| API-39 | DELETE | `/cart/items` | Xóa toàn bộ giỏ |
| API-40 | PUT | `/cart/promotion` | Áp dụng hoặc thay mã khuyến mãi |
| API-41 | DELETE | `/cart/promotion` | Bỏ mã khuyến mãi |
| API-42 | POST | `/cart/price-confirmations` | Xác nhận thay đổi giá |

- **Request/response:** Sản phẩm, số lượng hoặc promotion code → giỏ hàng, tổng tiền và vấn đề cần xử lý.
- **Xử lý lỗi:** 400 dữ liệu sai; 404 không tồn tại; 409 xung đột giá/tồn kho.
- **Quy tắc:** Server tính giá; giỏ chưa giữ tồn kho; xác nhận thay đổi giá trước mua.
- **Căn cứ:** Task 2, 2.1.5; 2.4.4 CartService, ShoppingCart.

## 7. Checkout và thanh toán — 3 endpoint

- **Mục đích:** Tính tổng, tạo đơn và thực hiện thanh toán.
- **Bên gọi và truy cập:** Khách đã đăng nhập; chỉ đơn hàng của mình.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-43 | POST | `/checkout/previews` | Xem trước tổng tiền và điều kiện checkout |
| API-44 | POST | `/orders` | Đặt hàng |
| API-45 | POST | `/orders/{orderId}/payment-attempts` | Tạo lần thanh toán mới hoặc thử lại |

- **Request/response:** Giao hàng, phương thức trả tiền và tổng đã xác nhận → đơn và thông tin thanh toán.
- **Thử lại SePay:** Gửi `previousPaymentId` từ chi tiết đơn. Backend đối chiếu hóa đơn cũ và trả `paymentId` cùng form `checkout`. Lần thử mới giữ nguyên hạn giữ hàng.
- **Xử lý lỗi:** 400 đầu vào sai; 409 giá/tồn kho/trạng thái; lỗi tích hợp có thể phục hồi.
- **Quy tắc:** Giữ tồn kho nguyên tử; checkout key và payment attempt chống xử lý lặp.
- **Căn cứ:** Task 2, 2.4.4 CheckoutService, PaymentService.

## 8. Đơn hàng khách hàng — 4 endpoint

- **Mục đích:** Xem và yêu cầu hủy đơn.
- **Bên gọi và truy cập:** Chủ đơn; chi tiết cho phép nhân viên có quyền phù hợp.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-46 | GET | `/orders` | Danh sách đơn của mình |
| API-47 | GET | `/orders/{orderId}` | Chi tiết, thanh toán và tracking |
| API-48 | POST | `/orders/{orderId}/cancellations` | Yêu cầu hủy đơn |
| API-83 | POST | `/orders/{orderId}/receipt-confirmations` | Xác nhận đã nhận hàng (bổ sung) |

- **Request/response:** Bộ lọc, ID hoặc lý do hủy → danh sách/chi tiết đơn và kết quả hủy. Chi tiết đơn có thêm `shipment` (hãng, mã vận đơn, trạng thái, số lần giao thất bại, các mốc thời gian), `deliveredAt`, `completedAt`; các field này bị lược khi chưa có giá trị.
- **API-83:** Không có body. Chỉ chủ đơn; đơn phải ở `DELIVERED` → chuyển `COMPLETED` và ghi lịch sử với người thực hiện là khách. 404 nếu không phải đơn của mình, 409 nếu đơn chưa giao. Nếu khách không xác nhận, hệ thống tự hoàn tất sau `app.orders.auto-complete-after` (mặc định 7 ngày).
- **Không hủy được** từ `READY_TO_SHIP` trở đi (đã có vận đơn).
- **Hủy đơn SePay:** Chủ đơn có thể hủy khi đơn còn hạn và SePay xác nhận đã đóng hóa đơn chưa thu tiền. Nếu SePay đã thu tiền, backend đối chiếu khoản thu và yêu cầu tải lại đơn.
- **Xử lý lỗi:** 403/404 lỗi truy cập; 409 không được hủy ở trạng thái hiện tại.
- **Quy tắc:** Bảo vệ ownership; snapshots giá/tên lịch sử; kiểm tra lại điều kiện hủy.
- **Căn cứ:** Task 2, 2.1.6; 2.4.5 OrderService.

## 9. Quản trị sản phẩm và tồn kho — 7 endpoint

- **Mục đích:** Duy trì sản phẩm, giá và tồn kho.
- **Bên gọi và truy cập:** Nhân viên có quyền MANAGE_CATALOG.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-49 | GET | `/admin/products` | Tra cứu catalog quản trị |
| API-50 | GET | `/admin/products/{productId}` | Chi tiết sản phẩm quản trị |
| API-51 | POST | `/admin/products` | Tạo sản phẩm |
| API-52 | PATCH | `/admin/products/{productId}` | Sửa thông tin, thông số và giá |
| API-53 | PATCH | `/admin/products/{productId}/status` | Bật hoặc ngừng bán |
| API-54 | GET | `/admin/inventory` | Xem tồn kho |
| API-55 | POST | `/admin/inventory/{productId}/adjustments` | Điều chỉnh tồn kho có lý do |

- **Request/response:** Thông tin, thông số, giá hoặc điều chỉnh tồn → sản phẩm/tồn kho mới.
- **Xử lý lỗi:** 400 dữ liệu sai; 403 thiếu quyền; 404 không tồn tại; 409 xung đột.
- **Quy tắc:** Kiểm tra thuộc tính theo category; phân biệt on-hand/reserved/available; ghi audit.
- **Căn cứ:** Task 2, 2.1.8; 2.4.4; 2.4.6.

## 10. Quản lý rule tương thích — 7 endpoint

- **Mục đích:** Quản lý tham số và kiểm thử rule.
- **Bên gọi và truy cập:** Nhân viên có quyền MANAGE_RULES.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-56 | GET | `/admin/compatibility-rules` | Danh sách rule |
| API-57 | GET | `/admin/compatibility-rules/{ruleId}` | Chi tiết rule |
| API-58 | PATCH | `/admin/compatibility-rules/{ruleId}/parameters` | Sửa tham số |
| API-59 | POST | `/admin/compatibility-rules/{ruleId}/test-cases` | Thêm test case |
| API-60 | DELETE | `/admin/compatibility-rules/{ruleId}/test-cases/{testCaseId}` | Xóa test case |
| API-61 | POST | `/admin/compatibility-rules/{ruleId}/test-runs` | Chạy bộ kiểm thử |
| API-62 | PATCH | `/admin/compatibility-rules/{ruleId}/status` | Bật hoặc tắt rule |

- **Request/response:** Tham số, test case, trạng thái → rule hoặc báo cáo test.
- **Xử lý lỗi:** 400 tham số sai; 403 thiếu quyền; 404 không tồn tại; 409 sai phiên bản.
- **Quy tắc:** Rule là kiểu kiểm tra được lập trình sẵn; versioning; mức blocking/warning/suggestion.
- **Căn cứ:** Task 2, 2.4.6 RuleManagementService.

## 11. Khuyến mãi — 5 endpoint

- **Mục đích:** Quản lý chương trình giảm giá.
- **Bên gọi và truy cập:** Nhân viên có quyền MANAGE_PROMOTIONS.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-63 | GET | `/admin/promotions` | Danh sách khuyến mãi |
| API-64 | GET | `/admin/promotions/{promotionId}` | Chi tiết khuyến mãi |
| API-65 | POST | `/admin/promotions` | Tạo khuyến mãi |
| API-66 | PATCH | `/admin/promotions/{promotionId}` | Sửa khuyến mãi |
| API-67 | PATCH | `/admin/promotions/{promotionId}/status` | Bật hoặc tắt |

- **Request/response:** Mã, giá trị, điều kiện và thời gian → thông tin khuyến mãi.
- **Xử lý lỗi:** 400 dữ liệu sai; 403 thiếu quyền; 404 không tồn tại; 409 trùng mã/xung đột.
- **Quy tắc:** Kiểm tra thời hạn, min order và usage limit tại checkout.
- **Căn cứ:** Task 2, 2.1.8; 2.4.4 PromotionService.

## 12. Xử lý đơn và giao hàng — 8 endpoint

- **Mục đích:** Thực hiện đơn, tạo vận đơn và xác nhận các nghiệp vụ thanh toán liên quan.
- **Bên gọi và truy cập:** Nhân viên có quyền xử lý tương ứng; phân quyền COD/refund phải chốt riêng.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-68 | GET | `/admin/orders` | Tra cứu đơn để xử lý |
| API-69 | PATCH | `/admin/orders/{orderId}/status` | Chuyển trạng thái hợp lệ |
| API-70 | POST | `/admin/orders/{orderId}/shipments` | Tạo vận đơn |
| API-71 | POST | `/admin/orders/{orderId}/delivery-syncs` | Đồng bộ trạng thái giao hàng |
| API-72 | POST | `/admin/payments/{paymentId}/cod-confirmations` | Xác nhận đã thu COD |
| API-73 | POST | `/admin/payments/{paymentId}/refund-confirmations` | Ghi nhận xác nhận hoàn tiền |
| API-84 | PATCH | `/admin/orders/{orderId}/shipments` | Sửa hãng / mã vận đơn trước khi lấy hàng (bổ sung) |
| API-85 | GET | `/admin/notifications/receipt-confirmations` | Đơn khách vừa xác nhận đã nhận hàng (bổ sung) |

- **Request/response:** Trạng thái, lý do hoặc reference → kết quả xử lý và trạng thái mới.
- **Vòng đời giao hàng (đã triển khai):**

  ```
  PROCESSING ─API-70─► READY_TO_SHIP ─PICKED_UP─► SHIPPING ─DELIVERED─► DELIVERED ─API-83 / tự động─► COMPLETED
                                                    │  ▲
                                               FAILED  RETRY
                                                    ▼  │
                                              DELIVERY_FAILED ─RETURNED─► RETURNED (COD) | REFUND_PENDING (SePay)
  ```

- **API-69:** chỉ còn chuyển giữa `CONFIRMED`, `PROCESSING`, `ON_HOLD`; các trạng thái giao hàng phải đi qua API-70/71.
- **API-70 / API-84:** body `{"carrier": "GHN", "trackingNumber": "GHN123"}` (bắt buộc, tối đa 80 / 120 ký tự). API-70 trả `201`, đơn phải ở `PROCESSING` và chưa có vận đơn. API-84 chỉ khi đơn ở `READY_TO_SHIP`.
- **API-71:** body `{"event": "PICKED_UP" | "DELIVERED" | "FAILED" | "RETRY" | "RETURNED"}`. `DELIVERED` với đơn COD ghi nhận payment `SUCCESS` (thay cho API-72 trong luồng giao hàng). `RETURNED` cộng lại tồn kho; COD → payment `CANCELLED`, đơn `RETURNED`; SePay → tạo payment hoàn tiền `PENDING`, đơn `REFUND_PENDING`. Webhook API-82 sau này dùng cùng tập sự kiện.
- **API-85:** query `since` (ISO date-time, mặc định 7 ngày trước), `limit` (1–100, mặc định 20) → `[{orderId, recipientName, total, confirmedAt}]`. Chỉ gồm lần chính khách xác nhận, không gồm lần hệ thống tự hoàn tất.
- Mọi API ghi đều trả `OrderResponse` mới nhất của đơn.
- **Xử lý lỗi:** 403 thiếu quyền; 404 không tồn tại; 409 chuyển trạng thái sai; lỗi provider.
- **Quy tắc:** Tạo vận đơn không đồng nghĩa đã giao hãng vận chuyển; xác nhận tiền cần chứng cứ.
- **Căn cứ:** Task 2, 2.4.5 OrderFulfillmentService, PaymentService.

## 13. Quản trị người dùng — 4 endpoint

- **Mục đích:** Quản lý tài khoản, nhân viên và quyền.
- **Bên gọi và truy cập:** Nhân viên có quyền MANAGE_USERS.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-74 | GET | `/admin/users` | Danh sách và tìm kiếm tài khoản |
| API-75 | POST | `/admin/staff` | Tạo nhân viên |
| API-76 | PATCH | `/admin/users/{userId}/status` | Khóa hoặc mở tài khoản |
| API-77 | PUT | `/admin/staff/{staffId}/permissions` | Cập nhật tập quyền |

- **Request/response:** Thông tin nhân viên, trạng thái hoặc permissions → tài khoản đã cập nhật.
- **Xử lý lỗi:** 400 dữ liệu sai; 403 thiếu quyền; 404 không tồn tại; 409 trùng tài khoản.
- **Quy tắc:** Kiểm tra quyền tại server và audit thay đổi tài khoản/quyền.
- **Căn cứ:** Task 2, 2.4.6 UserAdminService.

## 14. Báo cáo — 2 endpoint

- **Mục đích:** Tổng hợp sales, inventory và build-demand.
- **Bên gọi và truy cập:** Người có quyền VIEW_REPORTS.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-78 | GET | `/admin/reports/{reportType}` | Xem báo cáo theo loại |
| API-79 | GET | `/admin/reports/{reportType}/export` | Xuất báo cáo |

- **Request/response:** Loại báo cáo, thời gian, bộ lọc → báo cáo hoặc file CSV.
- **Xử lý lỗi:** 400 tham số sai; 403 thiếu quyền.
- **Quy tắc:** Thống nhất timezone và trạng thái được tính; không dữ liệu trả kết quả rỗng.
- **Căn cứ:** Task 2, 2.4.6 ReportService.

## 15. Audit log — 1 endpoint

- **Mục đích:** Tra cứu các thay đổi quan trọng.
- **Bên gọi và truy cập:** Người có quyền VIEW_AUDIT_LOG.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-80 | GET | `/admin/audit-logs` | Tra cứu audit log |

- **Request/response:** Actor, đối tượng, hành động và thời gian → danh sách log phân trang.
- **Xử lý lỗi:** 400 bộ lọc sai; 403 thiếu quyền.
- **Quy tắc:** Không expose API sửa log; không ghi hoặc trả secrets/password/token.
- **Căn cứ:** Task 2, 2.4.6 AuditService.search.

## 16. Callback tích hợp — 2 endpoint

- **Mục đích:** Nhận kết quả thanh toán và sự kiện giao hàng.
- **Bên gọi và truy cập:** Provider đã được xác minh, không dùng token khách hàng.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng |
|---|---|---|---|
| API-81 | POST | `/integrations/payments/sepay/ipn` | Nhận thông báo thanh toán SePay |
| API-82 | POST | `/integrations/delivery/{provider}/webhook` | Nhận sự kiện giao hàng |

- **API-81:** Nhận JSON từ SePay với header `X-Secret-Key`. Backend trả `200` khi đã xử lý thông báo và `401` khi header thiếu hoặc sai. Backend đối chiếu mã hóa đơn, số tiền và trạng thái giao dịch, đồng thời xử lý thông báo lặp.
- **Căn cứ:** Task 2, 2.3.2; 2.3.3.

## 17. CRM — 32 endpoint (bổ sung)

- **Mục đích:** Tracking hành vi xem sản phẩm, điểm quan tâm và vòng đời khách, theo dõi sản phẩm, thông báo và chiến dịch email gợi ý do nhân viên duyệt gửi, dashboard CRM. Thiết kế đầy đủ: [`crm.md`](crm.md).
- **Bên gọi và truy cập:** Tracking công khai (chỉ ghi khi có header `X-Anonymous-Id`, tức khách đã đồng ý cookie); theo dõi và lựa chọn email cần `ROLE_CUSTOMER`; hủy đăng ký dùng token HMAC; mọi API `/admin/crm/**` và `/admin/emails/test` cần nhân viên có quyền `CRM_MARKETING`.
- **Danh sách endpoint:**

| ID | Method | Endpoint | Chức năng | Truy cập |
|---|---|---|---|---|
| API-86 | GET | `/tracking/config` | Ngưỡng 'xem kỹ' cho frontend | Công khai |
| API-87 | POST | `/tracking/events` | Ghi event xem sản phẩm (VIEWED / ENGAGED) | Công khai + X-Anonymous-Id |
| API-88 | POST | `/tracking/identify` | Gộp lịch sử ẩn danh vào tài khoản | Khách hàng |
| API-89 | GET | `/watches` | Danh sách sản phẩm đang theo dõi | Khách hàng |
| API-90 | GET | `/watches/{productId}` | Trạng thái theo dõi một sản phẩm | Khách hàng |
| API-91 | PUT | `/watches/{productId}` | Theo dõi sản phẩm | Khách hàng |
| API-92 | DELETE | `/watches/{productId}` | Bỏ theo dõi sản phẩm | Khách hàng |
| API-93 | GET | `/me/marketing` | Xem lựa chọn nhận email gợi ý | Khách hàng |
| API-94 | PUT | `/me/marketing` | Bật / tắt nhận email gợi ý | Khách hàng |
| API-95 | POST | `/marketing/unsubscribe` | Hủy nhận email gợi ý 1 chạm | Token HMAC |
| API-96 | GET | `/admin/crm/access` | Nhân viên có quyền CRM không | Staff |
| API-97 | GET | `/admin/crm/overview` | Phễu vòng đời + việc đang chờ | CRM_MARKETING |
| API-98 | GET | `/admin/crm/dashboard` | Dashboard CRM 6 khối | CRM_MARKETING |
| API-99 | GET | `/admin/crm/top-products` | Sản phẩm được quan tâm nhiều nhất | CRM_MARKETING |
| API-100 | GET | `/admin/crm/customers` | Danh sách khách CRM | CRM_MARKETING |
| API-101 | GET | `/admin/crm/customers/{customerId}` | Hồ sơ 360° của khách | CRM_MARKETING |
| API-102 | GET | `/admin/crm/customers/{customerId}/activity` | Dòng thời gian hành vi | CRM_MARKETING |
| API-103 | GET | `/admin/crm/customers/{customerId}/emails` | Email marketing khách đã nhận | CRM_MARKETING |
| API-104 | PATCH | `/admin/crm/customers/{customerId}/assignee` | Giao / bỏ giao nhân viên phụ trách | CRM_MARKETING |
| API-105 | GET | `/admin/crm/staff` | Nhân viên có thể giao khách | CRM_MARKETING |
| API-106 | POST | `/admin/crm/profiles/refresh` | Tính lại giai đoạn mọi khách ngay | CRM_MARKETING |
| API-107 | GET | `/admin/crm/notices` | Đề xuất thông báo sản phẩm | CRM_MARKETING |
| API-108 | POST | `/admin/crm/notices/{id}/preview` | Xem trước email thông báo | CRM_MARKETING |
| API-109 | POST | `/admin/crm/notices/{id}/send` | Gửi thông báo cho mọi người theo dõi | CRM_MARKETING |
| API-110 | POST | `/admin/crm/notices/{id}/dismiss` | Bỏ qua đề xuất thông báo | CRM_MARKETING |
| API-111 | GET | `/admin/crm/campaigns` | Chiến dịch email gợi ý | CRM_MARKETING |
| API-112 | POST | `/admin/crm/campaigns/generate` | Quét ngay (giỏ hàng bỏ quên, lead nóng) | CRM_MARKETING |
| API-113 | GET | `/admin/crm/campaigns/{id}` | Chiến dịch + từng khách | CRM_MARKETING |
| API-114 | POST | `/admin/crm/campaigns/{id}/preview` | Xem trước email gợi ý | CRM_MARKETING |
| API-115 | POST | `/admin/crm/campaigns/{id}/send` | Gửi chiến dịch cho mọi khách đủ điều kiện | CRM_MARKETING |
| API-116 | POST | `/admin/crm/campaigns/{id}/dismiss` | Bỏ qua chiến dịch | CRM_MARKETING |
| API-117 | POST | `/admin/emails/test` | Gửi email thử qua hàng đợi | CRM_MARKETING |

- **Request/response:** Schema trong `openapi.yaml` (tag `crm`). Body của send / dismiss / preview là `{"message": "…"}` (tuỳ chọn, ≤ 1000 ký tự); preview trả `text/html`.
- **Xử lý lỗi:** 400 đầu vào hoặc token hủy đăng ký sai; 401 chưa đăng nhập; 403 thiếu `ROLE_CUSTOMER` hoặc `CRM_MARKETING`; 404 không tìm thấy; 409 đề xuất / chiến dịch đã được xử lý hoặc không còn người nhận.
- **Quy tắc:**
  - Không API nào gửi email trực tiếp: email vào `email_outbox` rồi job gửi; mỗi email có `dedupe_key` để không gửi trùng.
  - Thông báo sản phẩm và chiến dịch gợi ý chỉ được gửi khi nhân viên bấm; một lần bấm gửi cho toàn bộ danh sách; ghi `audit_logs`.
  - Chiến dịch gợi ý chỉ gửi cho khách opt-in, áp bộ lọc chặn (đã mua, hết hàng, tối đa 1 email / 48 giờ và 2 / tuần) cả lúc tạo và lúc gửi; email có link hủy đăng ký 1 chạm và header `List-Unsubscribe`.
- **Căn cứ:** Yêu cầu CRM bổ sung của nhóm (nhánh `feat/crm`); Nghị định 13/2023/NĐ-CP.

## Phạm vi và quyết định còn mở

- API-34 có thể là hành động frontend; giữ trong inventory theo danh sách 82 đã thống nhất để nhóm review.
- API-10 có thể gộp vào hồ sơ; API-49/50 có thể chia sẻ truy vấn với public catalog nhưng khác quyền/dữ liệu.
- Order–Shipment đã chốt 0..1 (cột `shipments.order_id` unique; mỗi đơn một vận đơn).
- API-83/84/85 được bổ sung ngoài danh sách 82 ban đầu khi triển khai luồng giao hàng.
- API-86 → API-117 (mục 17) được bổ sung khi triển khai CRM.
- Chưa có luồng `REFUND_PENDING → REFUNDED` (API-73) cho đơn SePay bị hoàn hàng.
- API-72/73 chỉ ghi nhận xác nhận có thẩm quyền; không tự đánh dấu đã thu/hoàn tiền dựa vào dữ liệu client.
- Phân quyền COD/refund và cơ chế kiểm tra optimistic version cần chốt.
- Return URL của SePay dẫn tới route React. Trang kết quả lấy trạng thái thanh toán từ backend.
- Provider giao hàng chưa chọn: method, signature và retry/ack của API-82 đang là đề xuất.
- Interface backend → AI service, payment query/refund và delivery provider là outbound ports; không cộng vào 82 inbound backend endpoint.
- Thông số ID, số tiền, địa chỉ, trạng thái, DTO và database phải đối chiếu Task 3.1 trước khi khóa hợp đồng.

## Nguồn

- Smart_PC_Builder_Task_2_Report.docx: mục 2.1, 2.3, 2.4 và Design Consistency Review.
- 3.1_3.2.docx: mô tả kiến trúc 3.2.
- [Tài liệu IPN của SePay](https://developer.sepay.vn/vi/cong-thanh-toan/IPN)

Các file gốc không được đóng gói trong repo.
