/**
 * Mock backend chạy trong trình duyệt — mô phỏng đúng endpoint + DTO của Spring Boot
 * (xem backend/src/main/java/.../controller). Bật bằng REACT_APP_USE_MOCK=true.
 * Dữ liệu catalog sinh từ backend/db/init/006_seed.sql (catalog.json).
 * State (giỏ, build, đơn, user) lưu localStorage để reload không mất.
 */
import catalog from "./catalog.json";
import { EMPTY_CONSTRAINTS, parsePrompt } from "../../features/builder/ai/parsePrompt";
import { fromApiConstraints, toApiConstraints } from "../../features/builder/ai/aiMapping";

const STORAGE_KEY = "smartpc-mock-db";
const DEMO_USERS = [
  { id: "af035721-b281-4066-bddd-a744c404a6c4", email: "customer@smartpc.vn", fullName: "Demo Customer", password: "Customer@123", role: "CUSTOMER", phone: "0901234567" },
  { id: "0d8e7230-ff36-4e2a-b5ae-59675a99842d", email: "admin@smartpc.vn", fullName: "Demo Admin", password: "Admin@123", role: "OWNER" },
  { id: "5b1c2a7e-3a7b-4c1e-9b7a-1c1d2e3f4a5b", email: "staff@smartpc.vn", fullName: "Trần B", password: "Staff@123", role: "STAFF" },
];

const uuid = () =>
  "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === "x" ? r : (r & 0x3) | 0x8).toString(16);
  });

function initialDb() {
  return {
    products: catalog.products,
    categories: catalog.categories,
    users: DEMO_USERS,
    tokens: {}, // accessToken -> userId
    carts: {}, // userId -> [{productId, quantity}]
    builds: {}, // buildId -> {buildId, userId, name, targetBudget, items:[{productId, quantity}], updatedAt}
    orders: [],
    addresses: {
      "af035721-b281-4066-bddd-a744c404a6c4": [
        { id: uuid(), recipientName: "Demo Customer", phone: "0901234567", street: "268 Lý Thường Kiệt", ward: "Phường 14, Quận 10", province: "TP. Hồ Chí Minh", isDefault: true },
      ],
    },
    audit: [],
  };
}

let db = load();
function load() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
    if (saved && Array.isArray(saved.products) && Array.isArray(saved.categories)) return saved;
  } catch {
    /* ignore */
  }
  return initialDb();
}
function persist() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(db));
  } catch {
    /* ignore */
  }
}
export function resetMockDb() {
  db = initialDb();
  persist();
}

class HttpError extends Error {
  constructor(status, message, code) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

const categoryCode = (categoryId) => db.categories.find((c) => c.id === categoryId)?.code;
const findProduct = (id) => db.products.find((p) => p.id === id);
const userDto = (u) => ({ id: u.id, fullName: u.fullName, email: u.email, role: u.role });

function issueTokens(user) {
  const accessToken = `mock-at-${uuid()}`;
  const refreshToken = `mock-rt-${uuid()}`;
  db.tokens[accessToken] = user.id;
  db.tokens[refreshToken] = user.id;
  persist();
  return { accessToken, refreshToken, expiresIn: 900, user: userDto(user) };
}

function currentUser(headers, required = true) {
  const token = (headers.authorization ?? headers.Authorization)?.replace("Bearer ", "");
  const userId = token && db.tokens[token];
  const user = userId && db.users.find((u) => u.id === userId);
  if (!user && required) throw new HttpError(401, "Bạn cần đăng nhập để tiếp tục.", "UNAUTHORIZED");
  return user;
}
function requireStaff(user) {
  if (!["STAFF", "OWNER"].includes(user.role)) throw new HttpError(403, "Bạn không có quyền truy cập.", "FORBIDDEN");
}

function paginate(list, params) {
  const page = Number(params.page ?? 0);
  const size = Number(params.size ?? 20);
  return { items: list.slice(page * size, page * size + size), page, size, totalItems: list.length };
}

function sortProducts(list, sort = "name,asc") {
  const [field, dir] = sort.split(",");
  const sign = dir === "desc" ? -1 : 1;
  return [...list].sort((a, b) => {
    const x = a[field];
    const y = b[field];
    if (typeof x === "number") return (x - y) * sign;
    return String(x).localeCompare(String(y), "vi") * sign;
  });
}

function filterProducts(params, { includeInactive = false } = {}) {
  let list = db.products.filter((p) => includeInactive || p.active);
  if (params.keyword) {
    const k = params.keyword.toLowerCase();
    list = list.filter((p) => `${p.name} ${p.brand} ${p.sku}`.toLowerCase().includes(k));
  }
  if (params.category) list = list.filter((p) => p.category === params.category);
  if (params.brand) {
    const brands = String(params.brand).split(",");
    list = list.filter((p) => brands.includes(p.brand));
  }
  if (params.minPrice) list = list.filter((p) => p.price >= Number(params.minPrice));
  if (params.maxPrice) list = list.filter((p) => p.price <= Number(params.maxPrice));
  if (String(params.inStock) === "true") list = list.filter((p) => p.availableQuantity > 0);
  return sortProducts(list, params.sort);
}

/* ---------------- Cart ---------------- */
function cartDto(userId) {
  const items = (db.carts[userId] || []).map(({ productId, quantity }) => {
    const p = findProduct(productId);
    return {
      productId,
      name: p.name,
      price: p.price,
      quantity,
      subtotal: p.price * quantity,
      available: p.active && p.availableQuantity >= quantity,
      availableQuantity: p.availableQuantity,
    };
  });
  return { items, total: items.reduce((s, i) => s + i.subtotal, 0) };
}
function addToCart(userId, productId, quantity) {
  const p = findProduct(productId);
  if (!p || !p.active) throw new HttpError(404, "Sản phẩm không tồn tại.");
  const cart = db.carts[userId] || (db.carts[userId] = []);
  const line = cart.find((i) => i.productId === productId);
  const next = (line?.quantity || 0) + quantity;
  if (next > p.availableQuantity) throw new HttpError(409, `Chỉ còn ${p.availableQuantity} sản phẩm trong kho.`, "OUT_OF_STOCK");
  if (line) line.quantity = next;
  else cart.push({ productId, quantity });
}

/* ---------------- Build + compatibility (giống CompatibilityService) ---------------- */
function compatibility(products) {
  const by = (c) => products.find((p) => p.category === c);
  const results = [];
  const compare = (rule, a, b, key, desc) => {
    if (!a || !b) return;
    const x = a.specifications?.[key];
    const y = b.specifications?.[key];
    if (x == null || y == null) results.push({ rule, status: "UNKNOWN", message: `Chưa đủ thông tin để kiểm tra ${desc}.` });
    else if (String(x).toUpperCase() !== String(y).toUpperCase())
      results.push({ rule, status: "WARNING", message: `${desc} không khớp: ${x} / ${y}.` });
    else results.push({ rule, status: "PASS", message: `${desc} khớp: ${x}.` });
  };
  compare("CPU_MAINBOARD_SOCKET", by("CPU"), by("MAINBOARD"), "socket", "Socket CPU và mainboard");
  compare("RAM_MAINBOARD_TYPE", by("RAM"), by("MAINBOARD"), "ramType", "Loại RAM và mainboard");
  // Rule bổ sung phía FE-mock (backend có thể thêm sau): công suất nguồn
  const psu = by("PSU");
  const gpu = by("GPU");
  if (psu && gpu && gpu.specifications?.recommendedPsuW) {
    const ok = psu.specifications.wattage >= gpu.specifications.recommendedPsuW;
    results.push({
      rule: "PSU_WATTAGE",
      status: ok ? "PASS" : "WARNING",
      message: ok
        ? `Nguồn ${psu.specifications.wattage}W đủ cho ${gpu.specifications.chipset}.`
        : `Nguồn ${psu.specifications.wattage}W thấp hơn mức khuyến nghị ${gpu.specifications.recommendedPsuW}W của GPU.`,
    });
  }
  return results;
}
function buildDto(build) {
  const items = build.items.map(({ productId, quantity }) => {
    const p = findProduct(productId);
    return { productId, category: p.category, name: p.name, price: p.price, quantity, active: p.active, availableQuantity: p.availableQuantity };
  });
  const products = build.items.map((i) => findProduct(i.productId));
  return {
    buildId: build.buildId,
    name: build.name,
    targetBudget: build.targetBudget,
    total: items.reduce((s, i) => s + i.price * i.quantity, 0),
    items,
    compatibility: compatibility(products),
    updatedAt: build.updatedAt,
  };
}
function ownBuild(user, buildId) {
  const b = db.builds[buildId];
  if (!b || b.userId !== user.id) throw new HttpError(404, "Không tìm thấy cấu hình.");
  return b;
}

/* ---------------- Orders ---------------- */
function orderDto(o) {
  return o;
}

/* ---------------- AI build (chưa có ở backend) ---------------- */
function aiGenerate({ budget = 25000000, purpose = "GAMING", preferences = {} }) {
  const pick = (cat, ratio, filter = () => true) => {
    const list = db.products.filter((p) => p.category === cat && p.active && p.availableQuantity > 0 && filter(p));
    const target = budget * ratio;
    return list.sort((a, b) => Math.abs(a.price - target) - Math.abs(b.price - target))[0];
  };
  const socketPref = preferences.cpuBrand === "AMD" ? "AM5" : preferences.cpuBrand === "Intel" ? "LGA1700" : null;
  const gpuWeight = purpose === "GAMING" ? 0.35 : purpose === "WORKSTATION" ? 0.25 : 0.15;
  const cpu = pick("CPU", 0.2, (p) => !socketPref || p.specifications.socket === socketPref);
  const mainboard = pick("MAINBOARD", 0.12, (p) => p.specifications.socket === cpu?.specifications.socket);
  const ram = pick("RAM", 0.08, (p) => p.specifications.ramType === mainboard?.specifications.ramType);
  const gpu = pick("GPU", gpuWeight);
  const storage = pick("STORAGE", 0.07);
  const psu = pick("PSU", 0.06, (p) => !gpu || p.specifications.wattage >= gpu.specifications.recommendedPsuW);
  const pcCase = pick("CASE", 0.05);
  const cooler = pick("COOLER", 0.04, (p) => !cpu || (p.specifications.sockets || []).includes(cpu.specifications.socket));
  const parts = [cpu, mainboard, ram, gpu, storage, psu, pcCase, cooler].filter(Boolean);
  return {
    summary: `Cấu hình ${purpose === "GAMING" ? "gaming" : purpose === "WORKSTATION" ? "đồ hoạ / làm việc nặng" : "văn phòng"} tối ưu cho ngân sách ${budget.toLocaleString("vi-VN")}đ.`,
    items: parts.map((p) => ({ productId: p.id, category: p.category, name: p.name, price: p.price, quantity: 1, reason: reasonFor(p, purpose) })),
    total: parts.reduce((s, p) => s + p.price, 0),
    compatibility: compatibility(parts),
  };
}
function reasonFor(p, purpose) {
  const s = p.specifications || {};
  switch (p.category) {
    case "CPU": return `${s.cores} nhân / ${s.threads} luồng, socket ${s.socket}.`;
    case "MAINBOARD": return `Chipset ${s.chipset}, hỗ trợ ${s.ramType}, khớp socket CPU.`;
    case "RAM": return `${s.capacityGB}GB ${s.ramType} đủ cho ${purpose === "GAMING" ? "game" : "đa nhiệm"}.`;
    case "GPU": return `${s.chipset} ${s.vramGB}GB VRAM.`;
    case "PSU": return `${s.wattage}W ${s.efficiency}, dư công suất cho GPU.`;
    default: return "Phù hợp ngân sách và tương thích với các linh kiện còn lại.";
  }
}

/* ---------------- Router ---------------- */
const routes = [];
const on = (method, pattern, handler) => {
  const keys = [];
  const source = pattern.replace(/:(\w+)/g, (_, k) => {
    keys.push(k);
    return "([^/]+)";
  });
  const re = new RegExp(`^${source}$`);
  routes.push({ method, re, keys, handler });
};

// Auth
on("POST", "/auth/login", ({ body }) => {
  const u = db.users.find((x) => x.email.toLowerCase() === String(body.email).toLowerCase());
  if (!u || u.password !== body.password) throw new HttpError(401, "Email hoặc mật khẩu không đúng.", "INVALID_CREDENTIALS");
  return issueTokens(u);
});
on("POST", "/auth/register", ({ body }) => {
  if (db.users.some((x) => x.email.toLowerCase() === String(body.email).toLowerCase()))
    throw new HttpError(409, "Email đã được sử dụng.", "EMAIL_EXISTS");
  if (!body.password || body.password.length < 8) throw new HttpError(400, "Mật khẩu tối thiểu 8 ký tự.", "VALIDATION");
  const u = { id: uuid(), email: body.email, fullName: body.fullName, password: body.password, role: "CUSTOMER", phone: body.phone };
  db.users.push(u);
  persist();
  return userDto(u);
});
on("POST", "/auth/refresh", ({ body }) => {
  const userId = db.tokens[body.refreshToken];
  const u = db.users.find((x) => x.id === userId);
  if (!u) throw new HttpError(401, "Phiên đăng nhập đã hết hạn.");
  return issueTokens(u);
});
on("POST", "/auth/logout", () => null);
on("POST", "/auth/forgot-password", () => ({ message: "Nếu email tồn tại, liên kết đặt lại mật khẩu đã được gửi." }));

// Account (chưa có ở backend)
on("GET", "/me", ({ headers }) => {
  const u = currentUser(headers);
  return { ...userDto(u), phone: u.phone || "" };
});
on("PATCH", "/me", ({ headers, body }) => {
  const u = currentUser(headers);
  Object.assign(u, { fullName: body.fullName ?? u.fullName, phone: body.phone ?? u.phone });
  persist();
  return { ...userDto(u), phone: u.phone || "" };
});
on("POST", "/me/password", ({ headers, body }) => {
  const u = currentUser(headers);
  if (u.password !== body.currentPassword) throw new HttpError(400, "Mật khẩu hiện tại không đúng.");
  u.password = body.newPassword;
  persist();
  return null;
});
on("GET", "/me/addresses", ({ headers }) => db.addresses[currentUser(headers).id] || []);
on("POST", "/me/addresses", ({ headers, body }) => {
  const u = currentUser(headers);
  const list = db.addresses[u.id] || (db.addresses[u.id] = []);
  const a = { id: uuid(), ...body, isDefault: list.length === 0 || !!body.isDefault };
  if (a.isDefault) list.forEach((x) => (x.isDefault = false));
  list.push(a);
  persist();
  return a;
});
on("PUT", "/me/addresses/:id", ({ headers, body, p }) => {
  const list = db.addresses[currentUser(headers).id] || [];
  const a = list.find((x) => x.id === p.id);
  if (!a) throw new HttpError(404, "Không tìm thấy địa chỉ.");
  if (body.isDefault) list.forEach((x) => (x.isDefault = false));
  Object.assign(a, body);
  persist();
  return a;
});
on("DELETE", "/me/addresses/:id", ({ headers, p }) => {
  const u = currentUser(headers);
  db.addresses[u.id] = (db.addresses[u.id] || []).filter((x) => x.id !== p.id);
  persist();
  return null;
});

// Catalog
on("GET", "/categories", () => db.categories);
on("GET", "/products", ({ params }) => paginate(filterProducts(params), params));
// Flash sale: mock không có chiến dịch (backend trả 204) -> giao diện hiển thị như bình thường.
on("GET", "/flash-sales/current", () => null);
on("GET", "/products/:id", ({ p }) => {
  const prod = findProduct(p.id);
  if (!prod) throw new HttpError(404, "Không tìm thấy sản phẩm.", "NOT_FOUND");
  return prod;
});

// Cart
on("GET", "/cart", ({ headers }) => cartDto(currentUser(headers).id));
on("POST", "/cart/items", ({ headers, body }) => {
  const u = currentUser(headers);
  addToCart(u.id, body.productId, Number(body.quantity));
  persist();
  return cartDto(u.id);
});
on("PATCH", "/cart/items/:productId", ({ headers, body, p }) => {
  const u = currentUser(headers);
  const line = (db.carts[u.id] || []).find((i) => i.productId === p.productId);
  if (!line) throw new HttpError(404, "Sản phẩm không có trong giỏ.");
  const prod = findProduct(p.productId);
  if (body.quantity > prod.availableQuantity) throw new HttpError(409, `Chỉ còn ${prod.availableQuantity} sản phẩm trong kho.`);
  line.quantity = Number(body.quantity);
  persist();
  return cartDto(u.id);
});
on("DELETE", "/cart/items/:productId", ({ headers, p }) => {
  const u = currentUser(headers);
  db.carts[u.id] = (db.carts[u.id] || []).filter((i) => i.productId !== p.productId);
  persist();
  return cartDto(u.id);
});

// Builds
on("POST", "/builds", ({ headers, body }) => {
  const u = currentUser(headers);
  const b = { buildId: uuid(), userId: u.id, name: body.name || "Cấu hình của tôi", targetBudget: body.targetBudget ?? null, items: [], updatedAt: new Date().toISOString() };
  db.builds[b.buildId] = b;
  persist();
  return buildDto(b);
});
on("GET", "/builds", ({ headers }) => {
  const u = currentUser(headers);
  return Object.values(db.builds)
    .filter((b) => b.userId === u.id)
    .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt))
    .map(buildDto);
});
on("GET", "/builds/:buildId", ({ headers, p }) => buildDto(ownBuild(currentUser(headers), p.buildId)));
on("PATCH", "/builds/:buildId", ({ headers, p, body }) => {
  const b = ownBuild(currentUser(headers), p.buildId);
  if (body.name != null) b.name = body.name;
  if (body.targetBudget !== undefined) b.targetBudget = body.targetBudget;
  b.updatedAt = new Date().toISOString();
  persist();
  return buildDto(b);
});
on("PUT", "/builds/:buildId/items", ({ headers, p, body }) => {
  const b = ownBuild(currentUser(headers), p.buildId);
  const prod = findProduct(body.productId);
  if (!prod) throw new HttpError(404, "Không tìm thấy sản phẩm.");
  // mỗi category 1 slot (trừ RAM/STORAGE có thể tăng số lượng)
  b.items = b.items.filter((i) => findProduct(i.productId).category !== prod.category);
  b.items.push({ productId: prod.id, quantity: Number(body.quantity) || 1 });
  b.updatedAt = new Date().toISOString();
  persist();
  return buildDto(b);
});
on("DELETE", "/builds/:buildId/items/:productId", ({ headers, p }) => {
  const b = ownBuild(currentUser(headers), p.buildId);
  b.items = b.items.filter((i) => i.productId !== p.productId);
  b.updatedAt = new Date().toISOString();
  persist();
  return buildDto(b);
});
on("DELETE", "/builds/:buildId", ({ headers, p }) => {
  ownBuild(currentUser(headers), p.buildId);
  delete db.builds[p.buildId];
  persist();
  return null;
});
on("POST", "/builds/:buildId/cart", ({ headers, p }) => {
  const u = currentUser(headers);
  const b = ownBuild(u, p.buildId);
  b.items.forEach((i) => addToCart(u.id, i.productId, i.quantity));
  persist();
  return cartDto(u.id);
});

// AI Builder — mô phỏng AiBuilderController. Trích ràng buộc bằng regex thay cho LLM; "#error" → FALLBACK.
on("POST", "/ai/constraints", ({ body }) => {
  const prompt = body.prompt || "";
  if (prompt.includes("#error")) return { status: "FALLBACK", constraints: body.previous, missing: [], question: null, prompt };
  const base = fromApiConstraints(body.previous, EMPTY_CONSTRAINTS);
  const constraints = toApiConstraints(parsePrompt(prompt, base));
  const missing = [!constraints.budget && "budget", !constraints.purpose && "purpose"].filter(Boolean);
  if (missing.length) {
    const question = missing.includes("budget") ? "Ngân sách dự kiến khoảng bao nhiêu?" : "Bạn dùng máy chủ yếu để chơi game, đồ hoạ, văn phòng hay lập trình?";
    return { status: "NEEDS_INFO", constraints, missing, question, prompt };
  }
  return { status: "NEEDS_CONFIRMATION", constraints, missing: [], question: null, prompt };
});
on("POST", "/ai/builds", ({ body }) => {
  const c = body.constraints || {};
  if (!c.budget || !c.purpose) throw new HttpError(400, "budget và purpose là bắt buộc", "VALIDATION_FAILED");
  const build = aiGenerate({ budget: c.budget, purpose: c.purpose, preferences: { cpuBrand: c.cpuBrand } });
  const issues = build.compatibility.filter((r) => r.status !== "PASS");
  const unmet = build.total > c.budget * 1.05 ? [`Ngân sách ${c.budget.toLocaleString("vi-VN")}đ chưa đủ: cấu hình tìm được là ${build.total.toLocaleString("vi-VN")}đ.`] : [];
  return {
    items: build.items,
    total: build.total,
    budget: c.budget,
    valid: !issues.some((r) => r.status === "WARNING") && unmet.length === 0,
    issues,
    tradeOffs: ["(Mock) Chia ngân sách theo tỉ lệ cố định cho từng loại linh kiện."],
    unmet,
    summary: build.summary,
  };
});

// Checkout + orders
on("GET", "/checkout/payment-options", ({ headers }) => {
  currentUser(headers);
  return { sepay: false };
});
/** Mock: chỉ các dòng được chọn (productIds) giống backend; không gửi = cả giỏ. */
function selectedCart(userId, productIds) {
  const cart = cartDto(userId);
  if (!productIds) return cart;
  const items = cart.items.filter((i) => productIds.includes(i.productId));
  return { ...cart, items, total: items.reduce((s, i) => s + i.subtotal, 0) };
}
on("POST", "/checkout/previews", ({ headers, body }) => {
  const u = currentUser(headers);
  const cart = selectedCart(u.id, body?.productIds);
  const problems = cart.items.filter((i) => !i.available);
  return { ...cart, shippingFee: 0, problems };
});
on("POST", "/orders", ({ headers, body }) => {
  const u = currentUser(headers);
  const cart = selectedCart(u.id, body.productIds);
  if (!cart.items.length) throw new HttpError(400, "Giỏ hàng trống.");
  if (cart.items.some((i) => !i.available)) throw new HttpError(409, "Một số sản phẩm đã hết hàng.", "OUT_OF_STOCK");
  if (Number(body.confirmedTotal) !== cart.total) throw new HttpError(409, "Giá sản phẩm đã thay đổi. Vui lòng xác nhận lại.", "PRICE_CHANGED");
  const order = {
    orderId: uuid(),
    code: `SPC${String(db.orders.length + 1001)}`,
    userId: u.id,
    customerName: u.fullName,
    status: "CONFIRMED",
    total: cart.total,
    paymentMethod: body.paymentMethod,
    shippingAddress: body.shippingAddress,
    createdAt: new Date().toISOString(),
    items: cart.items.map((i) => ({ productId: i.productId, productName: i.name, unitPrice: i.price, quantity: i.quantity })),
  };
  cart.items.forEach((i) => {
    findProduct(i.productId).availableQuantity -= i.quantity;
  });
  db.orders.unshift(order);
  const bought = new Set(cart.items.map((i) => i.productId));
  db.carts[u.id] = (db.carts[u.id] || []).filter((line) => !bought.has(line.productId));
  persist();
  return orderDto(order);
});
on("GET", "/orders", ({ headers, params }) => paginate(db.orders.filter((o) => o.userId === currentUser(headers).id), params));
on("GET", "/orders/:id", ({ headers, p }) => {
  const o = db.orders.find((x) => x.orderId === p.id && x.userId === currentUser(headers).id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  return o;
});
on("POST", "/orders/:id/cancellations", ({ headers, p, body }) => {
  const o = db.orders.find((x) => x.orderId === p.id && x.userId === currentUser(headers).id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  if (!["CONFIRMED", "PROCESSING", "ON_HOLD"].includes(o.status)) throw new HttpError(409, "Đơn hàng không thể hủy ở trạng thái hiện tại.");
  o.status = o.status === "CONFIRMED" ? "CANCELLED" : "CANCEL_REQUESTED";
  o.cancelReason = body?.reason;
  if (o.status === "CANCELLED") o.items.forEach((i) => (findProduct(i.productId).availableQuantity += i.quantity));
  persist();
  return o;
});

// Admin
on("GET", "/admin/products", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  return paginate(filterProducts(params, { includeInactive: true }), params);
});
on("POST", "/admin/products", ({ headers, body }) => {
  requireStaff(currentUser(headers));
  const { quantity, categoryId, ...rest } = body;
  const prod = { id: uuid(), active: true, imageUrl: null, specifications: {}, ...rest, availableQuantity: Number(quantity) || 0, category: categoryCode(categoryId) };
  db.products.push(prod);
  persist();
  return prod;
});
on("PATCH", "/admin/products/:id", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const prod = findProduct(p.id);
  const { quantity, categoryId, ...rest } = body;
  Object.assign(prod, rest);
  if (categoryId) prod.category = categoryCode(categoryId);
  if (quantity != null) prod.availableQuantity = Number(quantity);
  persist();
  return prod;
});
on("PATCH", "/admin/products/:id/status", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const prod = findProduct(p.id);
  prod.active = !!body.active;
  persist();
  return prod;
});
on("DELETE", "/admin/products/:id", ({ headers, p }) => {
  requireStaff(currentUser(headers));
  const prod = findProduct(p.id);
  if (!prod) throw new HttpError(404, "Không tìm thấy sản phẩm.");
  const inUse = Object.values(db.carts).some((items) => items.some((item) => item.productId === p.id))
    || Object.values(db.builds).some((build) => build.items.some((item) => item.productId === p.id))
    || db.orders.some((order) => order.items.some((item) => item.productId === p.id))
    || db.audit.some((entry) => entry.action === "INVENTORY_ADJUST" && entry.target === prod.sku);
  if (inUse) throw new HttpError(409, "Không thể xóa sản phẩm đã được sử dụng. Hãy ngừng bán sản phẩm.");
  db.products = db.products.filter((item) => item.id !== p.id);
  persist();
  return null;
});
on("POST", "/admin/inventory/:productId/adjustments", ({ headers, p, body }) => {
  const u = currentUser(headers);
  requireStaff(u);
  const prod = findProduct(p.productId);
  const quantityBefore = prod.availableQuantity;
  prod.availableQuantity = Math.max(0, prod.availableQuantity + Number(body.change));
  db.audit.unshift({ id: uuid(), at: new Date().toISOString(), actor: u.fullName, action: "INVENTORY_ADJUST", target: prod.sku, detail: `${body.change > 0 ? "+" : ""}${body.change} (${body.reason || "—"})` });
  persist();
  return { id: uuid(), productId: prod.id, change: Number(body.change), quantityBefore, quantityAfter: prod.availableQuantity, reason: body.reason, createdAt: new Date().toISOString() };
});
on("GET", "/admin/orders", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  let list = db.orders;
  if (params.status) list = list.filter((o) => o.status === params.status);
  return paginate(list, params);
});
on("GET", "/admin/orders/:id", ({ headers, p }) => {
  requireStaff(currentUser(headers));
  const o = db.orders.find((x) => x.orderId === p.id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  return o;
});
on("PATCH", "/admin/orders/:id/status", ({ headers, p, body }) => {
  const u = currentUser(headers);
  requireStaff(u);
  const o = db.orders.find((x) => x.orderId === p.id);
  o.status = body.status;
  db.audit.unshift({ id: uuid(), at: new Date().toISOString(), actor: u.fullName, action: "ORDER_STATUS", target: o.code, detail: body.status });
  persist();
  return o;
});
on("POST", "/admin/orders/:id/cancellation-decisions", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const o = db.orders.find((x) => x.orderId === p.id);
  o.status = !body.approved ? "PROCESSING" : o.paymentMethod === "SEPAY" ? "REFUND_PENDING" : "CANCELLED";
  if (o.status === "REFUND_PENDING") o.refund = { paymentId: uuid(), status: "PENDING", amount: o.total };
  if (body.approved) o.items.forEach((i) => (findProduct(i.productId).availableQuantity += i.quantity));
  persist();
  return o;
});
on("POST", "/admin/orders/:id/refund-confirmations", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const o = db.orders.find((x) => x.orderId === p.id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  if (o.status !== "REFUND_PENDING") throw new HttpError(409, "Đơn không ở trạng thái chờ hoàn tiền.");
  if (!body?.evidenceRef?.trim()) throw new HttpError(400, "Thiếu mã giao dịch hoàn tiền.");
  o.status = "REFUNDED";
  o.refund = { ...(o.refund || { paymentId: uuid(), amount: o.total }), status: "SUCCESS",
    evidenceRef: body.evidenceRef.trim(), completedAt: new Date().toISOString() };
  persist();
  return o;
});
// Quy tắc tương thích (FR-30): mock lưu trong bộ nhớ; chạy thử cần backend thật.
const mockRules = [
  { id: uuid(), name: "CPU_MAINBOARD_SOCKET", severity: "WARNING", active: true,
    parameters: { type: "MATCH", label: "Socket CPU và mainboard", left: { category: "CPU", spec: "socket" }, right: { category: "MAINBOARD", spec: "socket" } } },
  { id: uuid(), name: "PSU_POWER_BUDGET", severity: "WARNING", active: true,
    parameters: { type: "POWER_BUDGET", label: "Công suất nguồn so với mức tiêu thụ ước tính",
      consumers: [{ category: "CPU", spec: "tdpW" }, { category: "GPU", spec: "tdpW" }], supply: { category: "PSU", spec: "wattage" }, baseW: 100, margin: 1.2 } },
];
const ruleParams = (b) => {
  const { name, severity, ...parameters } = b;
  return parameters;
};
on("GET", "/admin/compatibility-rules", ({ headers }) => {
  requireStaff(currentUser(headers));
  return mockRules;
});
on("GET", "/admin/compatibility-rules/spec-options", ({ headers }) => {
  requireStaff(currentUser(headers));
  return db.categories.map((c) => {
    const keys = {};
    db.products.filter((p) => p.category === c.code).forEach((p) =>
      Object.entries(p.specifications || {}).forEach(([k, v]) => (keys[k] = typeof v === "number" ? "NUMBER" : "STRING")));
    return { category: c.code, categoryName: c.name, specs: Object.entries(keys).map(([key, valueType]) => ({ key, valueType, unit: null })) };
  });
});
on("POST", "/admin/compatibility-rules", ({ headers, body }) => {
  requireStaff(currentUser(headers));
  if (mockRules.some((r) => r.name === body.name)) throw new HttpError(409, "Rule name already exists");
  const rule = { id: uuid(), name: body.name, severity: body.severity, active: true, parameters: ruleParams(body) };
  mockRules.push(rule);
  return rule;
});
on("PUT", "/admin/compatibility-rules/:id", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const rule = mockRules.find((r) => r.id === p.id);
  if (!rule) throw new HttpError(404, "Rule not found");
  Object.assign(rule, { severity: body.severity, parameters: ruleParams(body) });
  return rule;
});
on("PATCH", "/admin/compatibility-rules/:id/status", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const rule = mockRules.find((r) => r.id === p.id);
  if (!rule) throw new HttpError(404, "Rule not found");
  rule.active = !!body.active;
  return rule;
});
on("POST", "/admin/compatibility-rules/tests", () => {
  throw new HttpError(400, "Chạy thử rule cần backend thật (chế độ mock không hỗ trợ).");
});
// Thanh toán SePay cần xem lại: chế độ mock không có SePay nên danh sách luôn rỗng.
on("GET", "/admin/payment-reviews", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  return { items: [], page: Number(params?.page || 0), size: Number(params?.size || 20), totalItems: 0 };
});
on("POST", "/admin/payment-reviews/:id/resolutions", ({ headers }) => {
  requireStaff(currentUser(headers));
  throw new HttpError(404, "Payment review not found");
});
/* ---- Vận chuyển (API-70/71/83/84/85), giả lập theo luồng backend ShipmentService ---- */
const DELIVERY_EVENTS = {
  PICKED_UP: { from: "READY_TO_SHIP", to: "SHIPPING", shipment: "IN_TRANSIT" },
  DELIVERED: { from: "SHIPPING", to: "DELIVERED", shipment: "DELIVERED" },
  FAILED: { from: "SHIPPING", to: "DELIVERY_FAILED", shipment: "DELIVERY_FAILED" },
  RETRY: { from: "DELIVERY_FAILED", to: "SHIPPING", shipment: "IN_TRANSIT" },
  RETURNED: { from: "DELIVERY_FAILED", to: "RETURNED", shipment: "RETURNED" },
};
function staffOrder(headers, id) {
  requireStaff(currentUser(headers));
  const o = db.orders.find((x) => x.orderId === id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  return o;
}
function requireTracking(body) {
  if (!body?.carrier?.trim() || !body?.trackingNumber?.trim()) throw new HttpError(400, "Cần nhập đơn vị vận chuyển và mã vận đơn.");
}
on("POST", "/admin/orders/:id/shipments", ({ headers, p, body }) => {
  const o = staffOrder(headers, p.id);
  requireTracking(body);
  if (o.status !== "PROCESSING" || o.shipment) throw new HttpError(409, "Chỉ tạo vận đơn cho đơn đang chuẩn bị.");
  o.shipment = { carrier: body.carrier.trim(), trackingNumber: body.trackingNumber.trim(), status: "PENDING", failedAttempts: 0 };
  o.status = "READY_TO_SHIP";
  persist();
  return o;
});
on("PATCH", "/admin/orders/:id/shipments", ({ headers, p, body }) => {
  const o = staffOrder(headers, p.id);
  requireTracking(body);
  if (o.status !== "READY_TO_SHIP") throw new HttpError(409, "Chỉ sửa vận đơn trước khi shipper lấy hàng.");
  Object.assign(o.shipment, { carrier: body.carrier.trim(), trackingNumber: body.trackingNumber.trim() });
  persist();
  return o;
});
on("POST", "/admin/orders/:id/delivery-syncs", ({ headers, p, body }) => {
  const o = staffOrder(headers, p.id);
  const rule = DELIVERY_EVENTS[body?.event];
  if (!rule) throw new HttpError(400, "Sự kiện giao hàng không hợp lệ.");
  if (o.status !== rule.from || !o.shipment) throw new HttpError(409, "Sự kiện không hợp lệ với trạng thái hiện tại.");
  const now = new Date().toISOString();
  o.status = rule.to;
  o.shipment.status = rule.shipment;
  if (body.event === "PICKED_UP") o.shipment.shippedAt = now;
  if (body.event === "FAILED") o.shipment.failedAttempts += 1;
  if (body.event === "DELIVERED") o.deliveredAt = o.shipment.deliveredAt = now;
  if (body.event === "RETURNED") {
    o.shipment.returnedAt = now;
    o.items.forEach((i) => (findProduct(i.productId).availableQuantity += i.quantity));
    if (o.paymentMethod === "SEPAY") o.status = "REFUND_PENDING";
  }
  persist();
  return o;
});
on("POST", "/orders/:id/receipt-confirmations", ({ headers, p }) => {
  const o = db.orders.find((x) => x.orderId === p.id && x.userId === currentUser(headers).id);
  if (!o) throw new HttpError(404, "Không tìm thấy đơn hàng.");
  if (o.status !== "DELIVERED") throw new HttpError(409, "Đơn hàng chưa được giao.");
  o.status = "COMPLETED";
  o.completedAt = new Date().toISOString();
  o.receiptConfirmedByCustomer = true;
  persist();
  return o;
});
on("GET", "/admin/notifications/receipt-confirmations", ({ headers }) => {
  requireStaff(currentUser(headers));
  return db.orders
    .filter((o) => o.receiptConfirmedByCustomer)
    .sort((a, b) => b.completedAt.localeCompare(a.completedAt))
    .map((o) => ({ orderId: o.orderId, recipientName: o.shippingAddress?.recipientName, total: o.total, confirmedAt: o.completedAt }));
});

on("GET", "/admin/reports/sales", ({ headers }) => {
  requireStaff(currentUser(headers));
  const by = {};
  db.orders.forEach((o) => {
    by[o.status] = by[o.status] || { status: o.status, orderCount: 0, orderValue: 0 };
    by[o.status].orderCount += 1;
    by[o.status].orderValue += o.total;
  });
  return Object.values(by);
});
on("GET", "/admin/reports/inventory", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  const threshold = Number(params.threshold ?? 5);
  return paginate(db.products.filter((p) => p.availableQuantity <= threshold), params);
});
on("GET", "/admin/staff", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  return paginate(db.users.filter((u) => u.role !== "CUSTOMER").map(userDto), params);
});
on("POST", "/admin/staff", ({ headers, body }) => {
  requireStaff(currentUser(headers));
  const u = { id: uuid(), email: body.email, fullName: body.fullName, password: body.password, role: "STAFF" };
  db.users.push(u);
  persist();
  return userDto(u);
});
on("PATCH", "/admin/staff/:id/role", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const u = db.users.find((x) => x.id === p.id);
  u.role = body.role;
  persist();
  return userDto(u);
});
on("PATCH", "/admin/staff/:id/permissions", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const u = db.users.find((x) => x.id === p.id);
  const base = (u.permissions || ["PRODUCT_MANAGE", "INVENTORY_MANAGE", "ORDER_MANAGE"]).filter((x) => !["FLASH_SALE_MANAGE", "CRM_MARKETING"].includes(x));
  u.permissions = [...base, ...body.permissions].sort();
  persist();
  return { ...userDto(u), permissions: u.permissions };
});
on("GET", "/admin/audit", ({ headers, params }) => {
  requireStaff(currentUser(headers));
  return paginate(db.audit, params);
});
on("POST", "/admin/categories", ({ headers, body }) => {
  requireStaff(currentUser(headers));
  if (db.categories.some((c) => c.code === body.code)) throw new HttpError(409, "Mã danh mục đã tồn tại.");
  const c = { id: uuid(), code: body.code, name: body.name };
  db.categories.push(c);
  persist();
  return c;
});
on("PATCH", "/admin/categories/:id", ({ headers, p, body }) => {
  requireStaff(currentUser(headers));
  const category = db.categories.find((c) => c.id === p.id);
  if (!category) throw new HttpError(404, "Không tìm thấy danh mục.");
  if (!body.name?.trim()) throw new HttpError(400, "Tên danh mục không được để trống.");
  category.name = body.name.trim();
  persist();
  return category;
});
on("DELETE", "/admin/categories/:id", ({ headers, p }) => {
  requireStaff(currentUser(headers));
  const category = db.categories.find((c) => c.id === p.id);
  if (!category) throw new HttpError(404, "Không tìm thấy danh mục.");
  if (db.products.some((product) => product.category === category.code)) throw new HttpError(409, "Không thể xóa danh mục đang có sản phẩm.");
  db.categories = db.categories.filter((c) => c.id !== p.id);
  persist();
  return null;
});

const delay = (ms) => new Promise((r) => setTimeout(r, ms));

/** Xử lý 1 request giả. Trả về {status, data} giống fetch. */
export async function mockFetch(method, path, { body, params = {}, headers = {} } = {}) {
  await delay(path.startsWith("/ai/") ? 1800 : 250);
  const route = routes.find((r) => r.method === method && r.re.test(path));
  if (!route) return { status: 404, data: { code: "NOT_FOUND", message: `Mock chưa hỗ trợ ${method} ${path}` } };
  const m = path.match(route.re);
  const p = Object.fromEntries(route.keys.map((k, i) => [k, decodeURIComponent(m[i + 1])]));
  try {
    const data = route.handler({ body: body || {}, params, headers, p });
    return { status: data === null ? 204 : 200, data: data === null ? null : JSON.parse(JSON.stringify(data)) };
  } catch (e) {
    if (e instanceof HttpError) return { status: e.status, data: { code: e.code, message: e.message } };
    return { status: 500, data: { message: e.message } };
  }
}
