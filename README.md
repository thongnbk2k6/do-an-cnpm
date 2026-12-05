# Smart PC Builder

## Chạy bằng Docker

Cần Docker Desktop đang chạy. Từ thư mục gốc:

```sh
docker compose up --build -d
docker compose ps
```

Mở http://localhost:3000. Frontend dùng API thật qua nginx tại `/api/`, backend kết nối PostgreSQL qua mạng Docker. Backend cũng có tại http://localhost:8080; PostgreSQL chỉ mở trên localhost cổng 5432. Lần đầu khởi tạo, các file trong `backend/db/init` tạo schema và dữ liệu demo.

Tài khoản demo: `customer@smartpc.vn / Customer@123` và `admin@smartpc.vn / Admin@123`. Mật khẩu database và JWT mặc định chỉ dành cho máy phát triển; có thể đặt `DB_PASSWORD` và `JWT_SECRET` qua biến môi trường trước khi chạy. `JWT_SECRET` phải là chuỗi Base64 giải mã ra ít nhất 32 byte.

```sh
docker compose logs -f backend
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

Sau đó build lại backend: `docker compose up --build -d backend`. Backend dùng `ddl-auto=validate`, nên nếu quên áp script thì backend báo lỗi thiếu bảng/cột khi khởi động.

Muốn làm lại từ đầu (**xóa toàn bộ dữ liệu**, seed lại): `docker compose down -v` rồi `docker compose up --build -d`.

**Quy ước khi thêm script mới:** đặt tên `NNN_mo_ta.sql` với số tiếp theo (không sửa file đã merge vào `main`); viết sao cho chạy lại không lỗi (`CREATE TABLE IF NOT EXISTS`, `ADD COLUMN IF NOT EXISTS`, `ON CONFLICT DO NOTHING`), vì có người sẽ áp tay vào database cũ.

Một số màn hình vẫn chưa có API backend: xem mục “Những gì backend chưa có” trong `frontend/README.md`.
