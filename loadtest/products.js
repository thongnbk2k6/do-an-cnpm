// Đo tải API xem danh sách sản phẩm qua Nginx (load balancer).
// Chạy: k6 run loadtest/products.js   (xem loadtest/README.md)
// Chỉ gọi GET công khai: không cần đăng nhập, không ghi dữ liệu vào DB.
import http from "k6/http";
import { check } from "k6";

const BASE = __ENV.BASE_URL || "http://localhost:3000";
const VUS = Number(__ENV.VUS || 200);        // số người dùng ảo lúc cao điểm
const HOLD = __ENV.HOLD || "60s";            // thời gian giữ tải cao điểm để đo

export const options = {
  stages: [
    { duration: "20s", target: 50 },   // warm-up: JVM vừa khởi động còn chậm
    { duration: "40s", target: VUS },  // tăng dần tải
    { duration: HOLD, target: VUS },   // giữ tải để đo ổn định
    { duration: "10s", target: 0 },    // giảm về 0
  ],
  thresholds: {
    http_req_failed: ["rate<0.01"],    // dưới 1% lỗi
    http_req_duration: ["p(95)<500"],  // 95% request dưới 500ms
  },
  summaryTrendStats: ["avg", "med", "p(90)", "p(95)", "max"],
};

export default function () {
  // 62 sản phẩm demo, 12 sản phẩm/trang -> trang 0..4 đều có dữ liệu
  const page = Math.floor(Math.random() * 5);
  const res = http.get(`${BASE}/api/v1/products?page=${page}&size=12`, {
    tags: { name: "GET /products" },   // gộp mọi trang vào một dòng thống kê
  });
  check(res, { "status 200": (r) => r.status === 200 });
}
