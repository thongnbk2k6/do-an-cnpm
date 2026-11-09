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

Một số màn hình vẫn chưa có API backend: xem mục “Những gì backend chưa có” trong `frontend/README.md`.
