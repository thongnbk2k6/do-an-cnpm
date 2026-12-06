# Đo tải bằng k6

Đo API `GET /api/v1/products` qua Nginx ở `http://localhost:3000`, so sánh 1 bản và 3 bản backend. Script chỉ đọc dữ liệu công khai, không đăng nhập và không ghi vào database.

Cần [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/) và hệ thống đang chạy (`docker compose up -d`, cả 3 backend healthy).

## Kịch bản

```sh
# A. 3 bản backend
k6 run --summary-export=loadtest/result-3.json loadtest/products.js

# B. 1 bản backend: tắt bớt 2 bản, Nginx tự bỏ qua bản đã tắt
docker compose stop backend2 backend3
k6 run --summary-export=loadtest/result-1.json loadtest/products.js
docker compose start backend2 backend3

# C. Failover dưới tải: chạy kịch bản A, khoảng giây thứ 60 mở terminal khác và
docker compose stop backend2
#    rồi xem http_req_failed cuối bài đo (gần 0% là đạt). Xong thì: docker compose start backend2
```

```sh
# D. Mô phỏng "mỗi backend một máy riêng": giới hạn mỗi bản 2 CPU (tạm thời, không sửa file)
for s in backend1 backend2 backend3; do docker update --cpus 2 smart_pc_builder-$s-1; done
#    chạy lại A và B như trên, rồi gỡ giới hạn bằng cách tạo lại container:
docker compose up -d --force-recreate --wait backend1 backend2 backend3
```

Tùy chỉnh qua biến môi trường: `-e VUS=300` (người dùng ảo lúc cao điểm, mặc định 200), `-e HOLD=120s` (thời gian giữ tải, mặc định 60s), `-e BASE_URL=...`.

Xem biểu đồ: thêm `--out web-dashboard=export=loadtest/report.html` (mở dashboard ở http://localhost:5665 trong lúc chạy và lưu file HTML khi xong).

## Đọc kết quả

| Chỉ số | Ý nghĩa |
|---|---|
| `http_reqs` (…/s) | thông lượng: số request/giây xử lý được |
| `http_req_duration` p(95) | 95% request nhanh hơn mức này |
| `http_req_failed` | tỉ lệ lỗi |

Ngưỡng đạt (thresholds trong script): lỗi < 1%, p95 < 500 ms.

## Kết quả đo (06/12/2026)

Máy: laptop 16 luồng CPU, Docker Desktop (WSL2) được cấp 16 CPU / 7,6 GB RAM; k6 chạy cùng máy. 200 người dùng ảo, mỗi lần đo ~130 giây, đo 1 lần mỗi kịch bản.

| Kịch bản | req/s | p95 | lỗi |
|---|---|---|---|
| 3 backend, không giới hạn CPU | 1 852 | 242 ms | 0% |
| 1 backend, không giới hạn CPU | 2 240 | 189 ms | 0% |
| 3 backend × 2 CPU | **1 784** | **358 ms** | 0% |
| 1 backend × 2 CPU | **713** | **585 ms** (vượt ngưỡng 500 ms) | 0% |

**Phân tích:**

- **Không giới hạn CPU, 1 bản nhanh hơn 3 bản.** Khi chỉ có 1 bản, nó dùng tới ~6,7 nhân CPU (đo bằng `docker stats`); thêm bản thì tổng CPU của máy vẫn vậy, lại tốn thêm chi phí cho 3 JVM. Chỗ nghẽn là CPU của cả máy (dùng chung cho k6, Nginx, backend và PostgreSQL ~2,8 nhân), không phải một bản backend, nên thêm bản trên cùng máy không giúp gì.
- **Giới hạn mỗi bản 2 CPU (giống mỗi bản một máy 2 nhân), 3 bản đạt thông lượng gấp ~2,5 lần 1 bản** (1 784 so với 713 req/s), p95 giảm từ 585 ms xuống 358 ms. Đây là tác dụng thật của load balancing: sức chịu tải tăng theo số máy. Không đạt đúng 3 lần vì PostgreSQL, Nginx và k6 vẫn dùng chung máy.
- **Không có request lỗi** ở mọi kịch bản. Khi tắt bớt backend, Nginx tự chuyển request sang bản còn sống.

## Lưu ý

- k6, Nginx, 3 backend và PostgreSQL chạy chung một máy nên tranh CPU với nhau: 3 bản thường không nhanh gấp 3 lần 1 bản. Cơ chế chia tải và failover mới là phần chứng minh được; muốn tăng sức chịu thật cần nhiều máy.
- Mỗi kịch bản nên chạy 2–3 lần, lấy trung bình; đóng bớt ứng dụng nặng khi đo.
- Kịch bản `products.js` chỉ đo API đọc công khai. Kịch bản checkout bên dưới dùng dữ liệu thử riêng.

## Flash sale – 500 khách tranh 20 suất

Chạy từ thư mục gốc với Docker Compose hỗ trợ `!reset` và Python 3.9 trở lên. k6 chạy trong mạng Docker, gửi request qua Nginx tới 3 backend như cửa hàng.

```sh
docker compose -f compose.yaml -f loadtest/compose.flash-sale.yaml build backend1 frontend
python loadtest/measure-flash-sale.py
```

Mỗi lượt tạo một project Compose, database `flash_sale_k6` và volume mới. Script `seed-flash-sale.sql` tạo 500 khách, một sản phẩm tồn kho 500, giá thường 200.000 ₫, giá sale 100.000 ₫, quota 20 và giới hạn 1 suất/khách. Có thể đổi số khách với `--customers N` (N > 20). Script đo tự dọn stack và volume thử sau mỗi lượt.

- **Tắt Redis.** Ba backend dùng `FLASH_SALE_REDIS_ENABLED=false`; chế độ này bỏ bước giữ suất Redis trước khóa sản phẩm, bỏ cache chiến dịch và dừng worker outbox. Trigger PostgreSQL vẫn ghi sự kiện. Container Redis chỉ chạy ở lượt bật.
- **Bật Redis.** Backend chạy cấu hình P5 mặc định. Cả hai lượt đều khóa sản phẩm và chốt giá trong PostgreSQL.
- **Tạo tải.** k6 đăng nhập từng tài khoản và xác nhận mọi giỏ đều có 1 sản phẩm ở giá sale, còn đủ 20 suất. Sau đó 500 VU cùng gửi checkout COD, mỗi VU đúng một lần với `confirmedTotal=100000`.
- **Điều kiện đạt.** Đúng 20 phản hồi 201 ở giá sale và 480 phản hồi 409 có mã `PRICE_OR_STOCK_CHANGED`. Script đối chiếu trong PostgreSQL số đơn, số khách mua được, số suất COD đã bán đúng giá và tồn kho sau cùng. Sai ngưỡng k6 hoặc lệch dữ liệu đều làm lệnh trả mã lỗi.
- **Số đo.** p95 chỉ tính thời gian HTTP của các checkout bị từ chối đúng lý do. CPU là trung bình và cực đại của các mẫu `docker stats` của PostgreSQL nhận được từ lúc gửi checkout đầu tiên đến lúc nhận phản hồi cuối cùng. 100% tương ứng một lõi CPU.

### Kết quả checkout ngày 06/12/2026

Docker Desktop có 16 CPU và 7,6 GiB RAM. k6 2.4.0, Nginx, ba backend và PostgreSQL 17 cùng chạy trên một máy. Mỗi cấu hình được đo một lượt với 500 VU.

| Redis | Đơn giá sale (201) | Hết suất (409) | p95 của 409 | CPU PostgreSQL TB / cao nhất | Cửa sổ đo CPU |
|---|---:|---:|---:|---:|---:|
| Tắt | 20 | 480 | 4,762 s | 29,5% / 44,0% | 10 mẫu / 5,04 s |
| Bật | 20 | 480 | 5,786 s | 34,2% / 52,4% | 12 mẫu / 6,09 s |

Ở cả hai lượt, PostgreSQL ghi đúng 20 đơn COD của 20 khách, mỗi đơn một suất giá 100.000 ₫, tồn kho cuối còn 480. Tất cả 480 phản hồi 409 ở mỗi lượt đều báo `PRICE_OR_STOCK_CHANGED`. Ở lượt bật, Redis ghi nhận lệnh ghi hash của Lua giữ suất.

Trong lần đo này, khi bật Redis, p95 của nhóm hết suất tăng khoảng 1,02 giây và CPU trung bình của PostgreSQL tăng 4,7 điểm phần trăm. P5 vẫn kiểm tra giá và quota trong PostgreSQL sau khóa ở cả hai cấu hình. Với một lượt đo ngắn cho mỗi cấu hình, kết quả xác nhận quota nhưng chưa đủ để kết luận về hiệu năng ở các mức tải khác.

Lượt thăm dò trước đó dùng k6 trên Windows qua cổng publish và để backend kết nối tới Redis đang ngừng chạy. PostgreSQL vẫn ghi đúng 20 đơn, nhưng k6 gặp lỗi kết nối, HTTP 504 và các HTTP 409 thiếu lý do. Hai lượt trong bảng dùng cùng mạng Docker và chế độ tắt chủ động. API đơn hàng hiện trả lý do xung đột trong trường `detail`.
