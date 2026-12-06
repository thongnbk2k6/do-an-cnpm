import http from "k6/http";
import exec from "k6/execution";
import { sleep } from "k6";
import { Counter, Trend } from "k6/metrics";

const base = __ENV.BASE_URL;
const vus = Number(__ENV.VUS || 500);
const product = "60000000-0000-0000-0000-000000000002";
const salePrice = 100000;
const quota = 20;
if (!base || !Number.isInteger(vus) || vus <= quota) {
  throw new Error("Cần BASE_URL của stack thử và VUS lớn hơn quota 20.");
}
const sold = new Counter("sale_orders");
const rejected = new Counter("price_conflicts");
const rejectedTime = new Trend("price_conflict_ms", true);
const checkoutWindow = new Trend("checkout_epoch_ms");
const checkoutStatuses = http.expectedStatuses(201, 409);

export const options = {
  scenarios: { checkout: { executor: "per-vu-iterations", vus, iterations: 1, maxDuration: "2m" } },
  setupTimeout: "5m",
  batchPerHost: 16,
  summaryTrendStats: ["min", "p(95)", "max"],
  thresholds: {
    sale_orders: ["count==20"],
    price_conflicts: [`count==${vus - quota}`],
    iterations: [`count==${vus}`],
    http_req_failed: ["rate==0"],
  },
};

function headers(token) {
  const result = { "Content-Type": "application/json" };
  if (token) result.Authorization = `Bearer ${token}`;
  return result;
}

function batchPost(path, payload, token) {
  return ["POST", `${base}/api/v1/${path}`, JSON.stringify(payload), { headers: headers(token) }];
}

export function setup() {
  const tokens = [];
  for (let first = 1; first <= vus; first += 16) {
    const logins = [];
    for (let n = first; n < first + 16 && n <= vus; n++) {
      logins.push(batchPost("auth/login", { email: `p6-${n}@example.invalid`, password: "FlashK6-test" }));
    }
    const carts = http.batch(logins).map((r) => {
      if (r.status !== 200 || !r.json("accessToken")) throw new Error(`Login lỗi: HTTP ${r.status}`);
      const token = r.json("accessToken");
      tokens.push(token);
      return batchPost("cart/items", { productId: product, quantity: 1 }, token);
    });
    for (const r of http.batch(carts)) {
      if (r.status !== 200 || r.json("total") !== salePrice || r.json("items.0.flashSale.remaining") !== quota) {
        throw new Error(`Giỏ chưa sẵn sàng hoặc quota ban đầu sai: HTTP ${r.status}`);
      }
    }
  }
  return { tokens, startAt: Date.now() + 3000 };
}

export default function ({ tokens, startAt }) {
  const params = { headers: headers(tokens[exec.vu.idInTest - 1]), responseCallback: checkoutStatuses };
  const body = JSON.stringify({
    paymentMethod: "COD", confirmedTotal: salePrice,
    shippingAddress: { recipientName: "Khách k6", phone: "0900000000", street: "1", ward: "A", province: "B" },
  });
  sleep(Math.max(0, startAt - Date.now()) / 1000);
  checkoutWindow.add(Date.now());
  const r = http.post(`${base}/api/v1/orders`, body, params);
  checkoutWindow.add(Date.now());
  if (r.status === 201 && r.json("orderId") && r.json("total") === salePrice) {
    sold.add(1);
  } else if (r.status === 409 && r.body.includes("PRICE_OR_STOCK_CHANGED")) {
    rejected.add(1);
    rejectedTime.add(r.timings.duration);
  } else if (exec.vu.idInTest <= 25) {
    console.error(`Checkout ngoài dự kiến: HTTP ${r.status} ${r.body?.slice(0, 200)}`);
  }
}
