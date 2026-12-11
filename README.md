# Smart PC Builder

## Chạy bằng Docker

Cần Docker Desktop đang chạy. Từ thư mục gốc:

```sh
docker compose up --build -d
docker compose ps
```

Mở http://localhost:3000. Nginx phục vụ frontend và chia các request `/api/` cho 3 bản backend (xem mục [Load balancing](#load-balancing-nginx)); backend kết nối PostgreSQL qua mạng Docker. Backend **không** mở port ra máy (không còn http://localhost:8080): mọi API phải đi qua Nginx. PostgreSQL chỉ mở trên localhost cổng 5432. Lần đầu khởi tạo, các file trong `backend/db/init` tạo schema và dữ liệu demo.

Tài khoản demo: `customer@smartpc.vn / Customer@123` (khách hàng), `admin@smartpc.vn / Admin@123` (owner) và `staff@smartpc.vn / Staff@123` (nhân viên, không có quyền flash sale/CRM). Mật khẩu database và JWT mặc định chỉ dành cho máy phát triển; có thể đặt `DB_PASSWORD` và `JWT_SECRET` qua biến môi trường trước khi chạy. `JWT_SECRET` phải là chuỗi Base64 giải mã ra ít nhất 32 byte.

```sh
docker compose logs -f backend1 backend2 backend3
docker compose down
```

Dữ liệu được giữ trong Docker volume `postgres_data` khi dừng. Các script SQL chỉ chạy tự động khi volume mới được tạo; nếu dùng database cũ, cần áp dụng các script mới theo thứ tự mà không xóa dữ liệu.

### Cập nhật database đang chạy

Sau khi pull code có file SQL mới trong `backend/db/init`, áp từng file mới theo thứ tự số (database phải đang chạy). Ví dụ với `012_crm_permissions.sql`:

```powershell
# PowerShell
Get-Content backend/db/init/012_crm_permissions.sql -Raw | docker compose exec -T database psql -U smartpc -d smart_pc_builder -v ON_ERROR_STOP=1
```

```sh
# bash
docker compose exec -T database psql -U smartpc -d smart_pc_builder -v ON_ERROR_STOP=1 < backend/db/init/012_crm_permissions.sql
```

Sau đó build lại backend: `docker compose up --build -d backend1 backend2 backend3`. Backend dùng `ddl-auto=validate`, nên nếu quên áp script thì backend báo lỗi thiếu bảng/cột khi khởi động.

Muốn làm lại từ đầu (**xóa toàn bộ dữ liệu**, seed lại): `docker compose down -v` rồi `docker compose up --build -d`.

**Quy ước khi thêm script mới:** đặt tên `NNN_mo_ta.sql` với số tiếp theo (không sửa file đã merge vào `main`); viết sao cho chạy lại không lỗi (`CREATE TABLE IF NOT EXISTS`, `ADD COLUMN IF NOT EXISTS`, `ON CONFLICT DO NOTHING`), vì có người sẽ áp tay vào database cũ.

## Flash sale

Chiến dịch flash sale đặt giá sale (kèm số suất, giới hạn mỗi khách) và giao diện cho một khoảng thời gian; hết giờ mọi nơi tự về giá thường.

- **Giá tính lúc có request** (`PricingService`), không sửa `products.price`, nên không cần job hoàn tác. `GET /api/v1/products` và chi tiết sản phẩm trả thêm `flashSale`; giỏ hàng và checkout tính tiền theo giá sale.
- **Không bán vượt suất:** checkout khóa dòng sản phẩm và khách hàng rồi mới đếm suất. Số suất đã bán được tính từ `order_items` (bỏ đơn đã hủy và đơn SePay quá hạn), nên đơn hủy tự trả suất.
- **Mỗi lúc chỉ 1 chiến dịch đã công bố** (ràng buộc `flash_sales_no_overlap` trong DB).
- API công khai: `GET /api/v1/flash-sales/current` (204 nếu không có chiến dịch nào đang diễn ra).
- Combo, PC Builder và email CRM hiển thị giá flash sale đang hiệu lực. Giá combo và build là giá tham khảo theo số lượng từng dòng, số suất và giới hạn mỗi khách. Giỏ hàng tính lại theo lịch sử mua của khách.
- Quản trị tại `/admin/flash-sales` với quyền `FLASH_SALE_MANAGE`. Tạo nháp, chọn sản phẩm, đặt giá và lịch theo giờ Việt Nam, xem trước banner rồi công bố. Chiến dịch đã lên lịch có thể hủy; chiến dịch đang chạy có thể kết thúc sớm. Hai lịch có thể nối tiếp nhau tại cùng một thời điểm.
- Redis lưu cache chiến dịch và giữ tạm các checkout đang xử lý. Backend luôn báo giá lại trong PostgreSQL, kể cả khi Redis báo hết suất hoặc không kết nối được. Script `019_flash_sale_outbox.sql` tạo outbox để worker xóa cache sau các thay đổi đơn đã commit.
- Báo cáo theo chiến dịch và từng sản phẩm. “Suất đã dùng” gồm cả đơn SePay đang giữ suất còn hạn. Doanh thu và số đơn tính theo dòng hàng có giá sale lúc đặt, bỏ đơn đã hủy hoặc hoàn tiền.
- **Database cũ:** áp `backend/db/init/018_flash_sales.sql` theo hướng dẫn ở trên; script tạo sẵn một chiến dịch demo 30 ngày.
- **Database cũ sau P5:** áp tiếp `backend/db/init/019_flash_sale_outbox.sql`. Redis chạy bằng Docker Compose.

## Load balancing (Nginx)

```
Trình duyệt ──► Nginx :3000 (container frontend)
                  ├─ /, /static/  → file React đã build
                  └─ /api/        → upstream backend_pool (round robin)
                                      ├─► backend1:8080  (chạy job @Scheduled)
                                      ├─► backend2:8080
                                      └─► backend3:8080
                                              └─► PostgreSQL (dùng chung)
```

- **Cấu hình:** `upstream backend_pool` trong [`frontend/nginx.conf`](frontend/nginx.conf); 3 service `backend1`–`backend3` trong [`compose.yaml`](compose.yaml) dùng chung image, chung database và chung `JWT_SECRET`, nên request vào bản nào cũng cho cùng kết quả (backend không giữ session).
- **Failover:** một bản lỗi 3 lần thì Nginx bỏ qua nó 30 giây; lỗi kết nối được thử lại ở bản khác. POST/PATCH (đặt hàng, thanh toán) không bị thử lại, nên không sinh đơn trùng. Nginx tra lại IP qua DNS của Docker, nên bản khởi động lại tự được dùng lại.
- **Job `@Scheduled`:** chỉ `backend1` chạy (`APP_JOBS_ENABLED=true`), tránh gửi email trùng; `backend2`/`backend3` chỉ phục vụ request. Nếu `backend1` dừng thì job tạm ngưng, request vẫn chạy bình thường.
- **Health check:** Docker gọi `/actuator/health` của từng bản; Nginx chỉ khởi động khi cả 3 healthy. Endpoint này không đi qua Nginx.
- **Kết nối DB:** mỗi bản tối đa 10 kết nối (`DB_POOL_SIZE`), 3 bản = 30, dưới giới hạn 100 của PostgreSQL.
- **Thêm/bớt bản:** thêm service `backend4` vào `compose.yaml` và dòng `server backend4:8080 ...;` vào `upstream`, rồi `docker compose up --build -d`.

Demo (bash):

```sh
# Header X-Upstream cho biết bản backend nào xử lý: IP luân phiên qua 3 bản
for i in $(seq 1 6); do curl -s -o /dev/null -D - "http://localhost:3000/api/v1/products?size=1" | grep -i x-upstream; done

# Tắt một bản: web vẫn chạy, request dồn sang 2 bản còn lại
docker compose stop backend2
docker compose start backend2      # bật lại, sau khi healthy tự nhận request trở lại

# Log Nginx ghi upstream=<IP:port> time=<giây> cho mỗi request API
docker compose logs -f frontend
```

**Phát triển frontend:** `npm start` proxy `/api` sang `localhost:8080`, nên khi dev frontend hãy chạy backend từ IDE (cần `database` và `mailpit`: `docker compose up -d database mailpit`).

**Giới hạn:** cả 3 bản chạy trên cùng một máy nên dùng chung CPU/RAM; phần demo được là cơ chế chia tải và failover. Muốn tăng sức chịu tải thật cần đặt các bản trên nhiều máy, và các tầng khác (cache, database, hàng đợi) là hướng mở rộng.

## CRM và email

Phân hệ CRM (tracking hành vi xem sản phẩm, điểm quan tâm, theo dõi sản phẩm, email thông báo và email gợi ý do nhân viên duyệt gửi, dashboard) được mô tả trong [`docs/crm.md`](docs/crm.md), gồm kịch bản demo từng bước.

- **Mailpit** chạy cùng `docker compose`: mọi email của hệ thống được giữ lại ở http://localhost:8025, không gửi ra ngoài. Backend chạy từ IDE thì gửi qua SMTP `localhost:1025`.
- **Database cũ:** CRM cần các script `012` → `017` trong `backend/db/init`; áp theo thứ tự như hướng dẫn ở trên.
- **Quyền:** tài khoản OWNER có sẵn quyền `CRM_MARKETING`; nhân viên STAFF cần được cấp trong bảng `staff_permissions`.
- **Biến môi trường** (đều có mặc định cho máy phát triển, xem `.env.example`): `APP_PUBLIC_URL` (địa chỉ frontend trong link email), `APP_API_URL` (địa chỉ API cho nút hủy đăng ký của Gmail / Yahoo; mặc định `http://localhost:3000`, đi qua Nginx), `UNSUBSCRIBE_SECRET` (khoá ký link hủy đăng ký; không đặt thì dùng `JWT_SECRET`), `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`. Mật khẩu SMTP thật chỉ để trong `.env`, không commit.

Một số màn hình vẫn chưa có API backend: xem mục “Những gì backend chưa có” trong `frontend/README.md`.
