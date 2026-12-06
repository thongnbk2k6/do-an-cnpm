# Bàn giao: viết report bổ sung (đọc file này đầu chat mới)

## Bối cảnh
- Hôm nay (06/12/2026) nộp report; **12/12/2026 demo**. Thầy không đọc code → report mô tả các tính năng **như đã hoàn thành theo thiết kế đã chốt**, code hoàn thiện dần trong 6 ngày cho khớp report trước demo.
- Người dùng sẽ gửi report hiện tại; Claude đọc, **đề xuất mục cần thêm/sửa, chờ duyệt rồi mới sửa**. Hỏi trong chat, không dùng popup câu hỏi.
- Report cũ: `D:\class_assignment\đồ án cnpm\report\report3\Smart_PC_Builder_Task_1_to_3_Report_v4.docx` (+ `_v4_preview.pdf`); hình và script sinh hình ở `report3/diagrams/v4/` và `diagrams/v4/scripts/` (render bằng headless Edge + diagrams.net viewer). Quy ước: EERD ký hiệu Chen; class diagram theo định dạng Figure 10 của v3 (enum hàng trên, class 3 ngăn, ◆ composition, ▷ generalization, có bội số). Sửa docx bằng script (kiểu `make_v4.py`), không sửa tay. Có thể người dùng gửi bản mới hơn → dùng bản họ gửi.

## Ranh giới khi viết (đã thống nhất với người dùng)
- **Được viết như đã xong:** tính năng, yêu cầu chức năng (FR), use case, kiến trúc, EERD / lược đồ quan hệ, class diagram, sequence diagram, luồng xử lý, thiết kế Redis, CI/CD.
- **Không bịa số liệu đo.** Chỉ dùng số đã đo thật (mục dưới). Phần chưa đo (k6 flash sale, so sánh có/không Redis): viết phương pháp đo + bảng tiêu chí, ô số liệu ghi "cập nhật sau khi đo".

## Số liệu thật đã có
- **k6 load balancer** (`GET /api/v1/products` qua Nginx, 200 VU, ~130 s, 06/12/2026; laptop 16 luồng, Docker 16 CPU / 7,6 GB; mỗi kịch bản đo 1 lần):

| Kịch bản | req/s | p95 | lỗi |
|---|---|---|---|
| 3 backend, không giới hạn CPU | 1 852 | 242 ms | 0% |
| 1 backend, không giới hạn CPU | 2 240 | 189 ms | 0% |
| 3 backend × 2 CPU | 1 784 | 358 ms | 0% |
| 1 backend × 2 CPU | 713 | 585 ms | 0% |

  Giải thích: không giới hạn CPU thì cả máy là nút thắt (1 backend dùng ~6,7 nhân), nên thêm bản cùng máy không lợi; giới hạn 2 CPU/bản (mô phỏng mỗi bản một máy) thì 3 bản ≈ 2,5× thông lượng. Failover: tắt 1 backend dưới tải vẫn 0% lỗi (đã thử thủ công, chưa chạy kịch bản C dưới tải k6). Chi tiết: `loadtest/README.md`.
- **Test:** backend 108 test pass (sau P1 flash sale, gồm 5 integration test flash sale + 6 unit test PricingService); frontend 32 test pass.

## Tính năng cần đưa vào report
1. **Nginx reverse proxy + load balancer** (đã xong, merge PR #4): `upstream backend_pool` round robin 3 bản `backend1..3`, `max_fails=3 fail_timeout=30s`, `resolve` qua DNS Docker, keepalive, retry không áp cho POST (không tạo đơn trùng), header `X-Upstream`, timeout riêng `/api/v1/ai/` 60 s; backend không mở cổng 8080; healthcheck `/actuator/health`; chỉ `backend1` chạy job `@Scheduled` (`APP_JOBS_ENABLED`); Hikari 10 kết nối/bản; `forward-headers-strategy=framework`. Giới hạn: cùng một máy, Postgres và Nginx là điểm đơn.
2. **Kiểm thử tải k6** (đã xong): `loadtest/products.js` + bảng trên.
3. **Flash sale** (thiết kế đầy đủ ở `docs/flash-sale-handoff.md`; P1 backend đã commit, P2 giao diện đã code chưa commit, P3–P8 chưa làm):
   - Chiến dịch có giá sale + **thiết lập giao diện** (badge, banner, màu chủ đạo) trong khoảng thời gian; hết giờ tự về bình thường vì giá tính lúc có request, không sửa `products.price`.
   - Vòng đời DRAFT → PUBLISHED (sắp diễn ra / đang diễn ra / đã kết thúc suy ra theo giờ) → CANCELLED; kết thúc sớm; tối đa 1 chiến dịch công bố (ràng buộc EXCLUDE trong DB).
   - Mỗi sản phẩm: giá sale, số suất (quota), giới hạn mỗi khách; số suất đã bán suy ra từ đơn hàng → đơn hủy / SePay quá hạn tự trả suất.
   - Mua qua giỏ hàng + checkout (COD/SePay); checkout khóa dòng khách + sản phẩm → không bán vượt suất; lệch giá → 409.
   - Giá sale hiện ở danh sách, chi tiết, giỏ, combo, PC Builder, email CRM; AI Builder tính ngân sách theo giá thường.
   - Trang admin `/admin/flash-sales` (danh sách, trình tạo có xem trước giao diện, chọn sản phẩm, công bố / kết thúc sớm / hủy, xem kết quả), quyền `FLASH_SALE_MANAGE`.
   - Bảng mới: `flash_sales`, `flash_sale_items`, cột `order_items.flash_sale_item_id` (script `018_flash_sales.sql`) → cập nhật EERD, lược đồ quan hệ, class diagram (FlashSale, FlashSaleItem, FlashSaleStatus, PricingService, FlashSaleService, quan hệ với Product, OrderItem, Staff).
4. **Redis** (thiết kế, P5): cache chiến dịch/giá (TTL 10 s, xóa khi publish/end/cancel); cổng chặn số suất bằng Lua nguyên tử cho cả đơn trước khi xuống DB; trả suất khi rollback/hủy/SePay hết hạn; job đồng bộ 30 s; Redis lỗi → quay về DB; Postgres là nơi quyết định cuối cùng.
5. **CI/CD** (thiết kế, P8): GitHub Actions — test backend (Postgres + Redis service), build + test frontend, `docker compose build`; CD đẩy image lên `ghcr.io` khi merge `main`.
6. (Tùy chọn) trigger CRM `FLASH_SALE`: báo khách quan tâm khi công bố chiến dịch.

## Gợi ý mục report có thể phải sửa (chờ xem report thật)
- Yêu cầu chức năng / phi chức năng (thêm FR flash sale, NFR chịu tải / sẵn sàng).
- Use case + đặc tả (Staff tạo & công bố chiến dịch; Customer mua sản phẩm flash sale).
- Kiến trúc triển khai (sơ đồ Nginx → 3 backend → Postgres + Redis; CI/CD pipeline).
- EERD, lược đồ quan hệ, class diagram, sequence diagram (checkout flash sale có Redis gate + khóa DB).
- Kiểm thử: unit/integration, k6 load balancer (số thật), k6 flash sale (phương pháp, chờ số).

## Việc đầu tiên ở chat mới
Hỏi / nhận từ người dùng: (1) file report hiện tại, (2) các mục thầy yêu cầu lần này, (3) chỉ phần của người dùng hay rà cả report. Đọc report → đề xuất danh sách thay đổi → chờ duyệt.
