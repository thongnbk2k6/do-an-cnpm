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
- Không đo login (bcrypt tốn CPU), API ghi (sinh dữ liệu rác) hay API AI (tốn quota).
