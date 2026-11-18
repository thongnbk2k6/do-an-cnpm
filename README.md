# Smart PC Builder

<<<<<<< HEAD
Bộ khung dự án nhóm CO3103: React frontend, Spring Boot backend và tài liệu API. Mục tiêu là đặt ranh giới và quy ước để triển khai tiếp, không dựng toàn bộ nghiệp vụ ngay.

**Trạng thái: skeleton; 0/82 API nghiệp vụ được triển khai.**

## Cấu trúc

```text
smart-pc-builder/
├── frontend/   React + Vite, feature folders, shared HTTP client
├── backend/    Spring Boot modular monolith, module/package TODOs
├── docs/       API design, draft OpenAPI, architecture, implementation plan
└── README.md
```

File `.gitignore` ở gốc chỉ phục vụ Git. Không có deploy stack hoặc source AI service riêng.

## Môi trường

- Node.js 22.13+ hoặc Node 24; npm 10+.
- JDK 17 (không chỉ JRE).
- Maven Wrapper sẽ tải Maven 3.9.16 ở lần chạy đầu; cần internet.
- Chưa cần database, Docker hoặc AI API key.

Phiên bản đã pin: React 19.3.1, Vite 8.3.4, Spring Boot 3.5.16. `package-lock.json` đi kèm để cài đặt tái lập.

## Chạy backend

```bash
cd backend
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Kiểm tra `http://localhost:8080/actuator/health` → `{"status":"UP"}`.

Ứng dụng chưa có controller nghiệp vụ. Security scaffold chỉ mở health; các route khác bị từ chối, không trả dữ liệu giả. Đây chưa phải JWT/RBAC hoàn chỉnh. Phải thay chính sách này có kiểm thử khi triển khai auth và public/provider routes.

## Chạy frontend

Mở terminal khác:

```bash
cd frontend
npm ci
npm run dev
```

Mở `http://localhost:5173`. Đây là trang khởi tạo, chưa phải giao diện sản phẩm. Vite proxy `/api` sang backend `localhost:8080`. `frontend/.env.example` chỉ chứa cấu hình công khai; không đưa secrets vào biến `VITE_*`.

## Kiểm tra trước khi commit

```bash
cd frontend
npm run lint
npm run build
```

Trong terminal backend:

```bash
cd backend
./mvnw verify
```

Nếu giải nén trên Linux mà mất quyền thực thi wrapper: `chmod +x backend/mvnw`.

## Tài liệu và điểm bắt đầu

- [API design](docs/api-design.md): 16 nhóm, đủ 82 endpoint với mục đích, bên gọi, request/response tổng quát, lỗi và quy tắc.
- [OpenAPI draft](docs/openapi.yaml): đủ 82 operation, tất cả `planned`; schema từng endpoint còn TODO. Không có Swagger UI runtime hay controller được sinh từ file này.
- [Architecture](docs/architecture.md): hướng phụ thuộc và ranh giới module.
- [Implementation plan](docs/implementation-plan.md): thứ tự triển khai và definition of done.
- [Verification](docs/verification.md): kết quả kiểm tra thực tế.

Trong backend, từng module có README phân công API và `package-info.java` ghi rõ trách nhiệm. Trong frontend, từng feature có README chỉ ra API cần tích hợp. Chỉ thêm DTO, use case, entity, repository và component khi bắt đầu một tính năng cụ thể.

## Những phần còn phải chốt

Database/migrations, DTO và ID, auth token + guest session, quyền COD/refund, shipment cardinality, payment expiry/idempotency, provider giao hàng và interface AI. Đối chiếu Task 1/2/3.1 trước khi khóa hợp đồng.

## Quy trình nhóm

Chọn một slice → chốt hợp đồng → code và kiểm thử end-to-end → cập nhật docs → mở PR. PR nêu API IDs, hành vi thay đổi, cách kiểm thử và việc còn thiếu. Không coi bộ khung hoặc mock response là tính năng hoàn thành.
=======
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
>>>>>>> sprint1
