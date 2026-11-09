# Smart PC Builder — frontend

Frontend React được chuyển thể từ `nguyenbavukhoa/ecommerceweb` (nhánh `main`, commit `ff20d053eaa1160c5f563505dd95e70222ddb8d3`). Bố cục, các component và style được giữ lại và điều chỉnh cho cửa hàng linh kiện PC.

## Chạy local

1. Khởi động PostgreSQL và backend Spring Boot tại `http://localhost:8080`.
2. Trong thư mục `frontend`, chạy `npm install` rồi `npm start`.
3. Mở địa chỉ React in ra trong terminal (mặc định `http://localhost:3000`). Proxy trong `package.json` chuyển `/api/v1` tới backend khi phát triển.

`npm run build` tạo bản production trong `build/`. Khi triển khai production, web server cần chuyển `/api/v1` tới backend; proxy của React chỉ hoạt động khi chạy development server.

Các màn hình đã nối gồm catalog, đăng ký/đăng nhập, giỏ hàng, checkout COD, đơn hàng và một số thao tác admin. Session lưu trong `sessionStorage`; refresh token được dùng để cấp lại access token. Xóa session khi đóng tab. PC Builder, thanh toán VNPay, các chức năng quản trị còn lại và phục hồi mật khẩu chưa có UI hoàn chỉnh.
