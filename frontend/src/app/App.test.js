/**
 * Smoke test toàn app chạy trên mock backend (src/api/mocks).
 * Chạy: npm test -- --watchAll=false
 */
import { render, screen, waitFor, fireEvent, within } from "@testing-library/react";
import App from "./App";
import { resetMockDb } from "../api/mocks/mockServer";
import { tokenStore } from "../api/tokenStore";
import { orderApi } from "../api/orderApi";

jest.setTimeout(30000);

beforeEach(() => {
  localStorage.clear();
  sessionStorage.clear();
  tokenStore.clear();
  resetMockDb();
  window.scrollTo = jest.fn();
  Element.prototype.scrollIntoView = jest.fn();
});
afterEach(() => jest.restoreAllMocks());

function renderAt(path) {
  window.history.pushState({}, "", path);
  return render(<App />);
}

async function loginAs(email, password) {
  renderAt("/login");
  fireEvent.change(await screen.findByLabelText(/Email/), { target: { value: email } });
  fireEvent.change(screen.getByLabelText(/^Mật khẩu/), { target: { value: password } });
  fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));
}

const PUBLIC_ROUTES = [
  ["/", /Build PC với AI/],
  ["/products?category=CPU", /^Bộ vi xử lý$/],
  ["/products?keyword=zzzz", /Không tìm thấy sản phẩm/],
  ["/compare", /Chưa có sản phẩm để so sánh/],
  ["/builder", /Cấu hình của tôi/],
  ["/builder/ai", /Mô tả chiếc PC bạn muốn/],
  ["/register", /Tạo tài khoản/],
  ["/forgot-password", /Gửi liên kết đặt lại/],
  ["/cart", /Đăng nhập để xem giỏ hàng/],
  ["/guides", /Ba cách chọn cấu hình/],
  ["/shipping-policy", /tự hoàn tất sau 7 ngày/],
  ["/deals", /chưa có chương trình flash sale|Giá sale áp dụng/],
  ["/trang-khong-ton-tai", /Trang đang được xây dựng/],
];

test.each(PUBLIC_ROUTES)("render %s", async (path, text) => {
  renderAt(path);
  expect((await screen.findAllByText(text, {}, { timeout: 5000 })).length).toBeGreaterThan(0);
});

test("trang chi tiết sản phẩm", async () => {
  renderAt("/products/10000000-0000-0000-0000-000000000001");
  expect(await screen.findByRole("heading", { name: "Intel Core i5-14400F" }, { timeout: 5000 })).toBeInTheDocument();
  expect(screen.getAllByText("LGA1700", { exact: false }).length).toBeGreaterThan(0);
});

async function openCheckoutPaymentStep() {
  await loginAs("customer@smartpc.vn", "Customer@123");
  // về trang chủ sau khi đăng nhập
  expect(await screen.findByText(/Demo Customer/, {}, { timeout: 5000 })).toBeInTheDocument();

  fireEvent.click((await screen.findAllByLabelText("Thêm vào giỏ hàng", {}, { timeout: 5000 }))[0]);
  expect(await screen.findByText("Đã thêm vào giỏ hàng", {}, { timeout: 5000 })).toBeInTheDocument();

  fireEvent.click(screen.getByText("Xem giỏ"));
  fireEvent.click(await screen.findByRole("button", { name: /Thanh toán \(\d+ sản phẩm\)/ }, { timeout: 5000 }));

  // chờ hồ sơ (họ tên, SĐT) được điền sẵn từ /me
  await screen.findByDisplayValue("0901234567", {}, { timeout: 5000 });
  fireEvent.click(screen.getByRole("button", { name: /Tiếp tục: Giao hàng/ }));
  fireEvent.click(await screen.findByRole("button", { name: /Tiếp tục: Thanh toán/ }));
}

async function openOrderReview() {
  fireEvent.click(await screen.findByRole("button", { name: /Tiếp tục: Xác nhận đơn/ }));
  fireEvent.click(await screen.findByLabelText(/Tôi đồng ý/));
}

test("khách: đăng nhập → thêm vào giỏ → checkout → đặt hàng COD", async () => {
  await openCheckoutPaymentStep();
  expect(screen.getAllByRole("radio")).toEqual([
    screen.getByRole("radio", { name: /Thanh toán khi nhận hàng \(COD\)/ }),
  ]);
  await openOrderReview();
  fireEvent.click(screen.getByRole("button", { name: /Đặt hàng ·/ }));

  expect(await screen.findByText("Đặt hàng thành công!", {}, { timeout: 8000 })).toBeInTheDocument();
  fireEvent.click(screen.getByText("Xem đơn hàng"));
  expect(await screen.findByText(/Theo dõi giao hàng/, {}, { timeout: 5000 })).toBeInTheDocument();
});

test("khách: chỉ thanh toán sản phẩm được chọn, phần còn lại ở lại giỏ", async () => {
  await loginAs("customer@smartpc.vn", "Customer@123");
  expect(await screen.findByText(/Demo Customer/, {}, { timeout: 5000 })).toBeInTheDocument();
  const addButtons = await screen.findAllByLabelText("Thêm vào giỏ hàng", {}, { timeout: 5000 });
  fireEvent.click(addButtons[0]);
  await screen.findAllByText("Đã thêm vào giỏ hàng", {}, { timeout: 5000 });
  fireEvent.click(addButtons[1]);
  await waitFor(() => expect(screen.getAllByText("Đã thêm vào giỏ hàng").length).toBeGreaterThan(0));

  fireEvent.click(screen.getAllByText("Xem giỏ")[0]);
  expect(await screen.findByRole("button", { name: /Thanh toán \(2 sản phẩm\)/ }, { timeout: 5000 })).toBeInTheDocument();
  const [first] = await screen.findAllByLabelText(/^Chọn .* để thanh toán$/);
  fireEvent.click(first);
  const pay = await screen.findByRole("button", { name: /Thanh toán \(1 sản phẩm\)/ });

  const place = jest.spyOn(orderApi, "place");
  fireEvent.click(pay);
  await screen.findByDisplayValue("0901234567", {}, { timeout: 5000 });
  fireEvent.click(screen.getByRole("button", { name: /Tiếp tục: Giao hàng/ }));
  fireEvent.click(await screen.findByRole("button", { name: /Tiếp tục: Thanh toán/ }));
  await openOrderReview();
  fireEvent.click(screen.getByRole("button", { name: /Đặt hàng ·/ }));
  expect(await screen.findByText("Đặt hàng thành công!", {}, { timeout: 8000 })).toBeInTheDocument();
  expect(place.mock.calls[0][0].productIds).toHaveLength(1);
  const cart = await orderApi.preview();
  expect(cart.items).toHaveLength(1);   // sản phẩm không chọn vẫn còn trong giỏ
});

test("khách: gửi lại đơn SePay với cùng khóa nếu mất phản hồi", async () => {
  jest.spyOn(orderApi, "paymentOptions").mockResolvedValue({ sepay: true });
  const preview = jest.spyOn(orderApi, "preview");
  const recoveredOrder = {
    orderId: "0186bc2b-3cd5-4df4-abcf-ff6739016823",
    status: "PENDING_PAYMENT",
    paymentMethod: "SEPAY",
    payment: { status: "PENDING", appliedToOrder: false },
    total: 4290000,
    createdAt: new Date().toISOString(),
    shippingAddress: { recipientName: "Demo Customer", phone: "0901234567", street: "Test", ward: "Test", province: "Test" },
    items: [],
  };
  const place = jest.spyOn(orderApi, "place")
    .mockRejectedValueOnce(new TypeError("Mất kết nối"))
    .mockResolvedValueOnce(recoveredOrder);
  jest.spyOn(orderApi, "get").mockResolvedValue(recoveredOrder);
  const uuid = "ec16cb64-d06c-4818-bd47-d91f1cdcb351";
  const originalCrypto = Object.getOwnPropertyDescriptor(window, "crypto");
  Object.defineProperty(window, "crypto", { configurable: true, value: { randomUUID: () => uuid } });

  try {
    await openCheckoutPaymentStep();
    const sepay = await screen.findByRole("radio", { name: /Chuyển khoản QR qua SePay/ });
    expect(screen.getAllByRole("radio")).toEqual([
      screen.getByRole("radio", { name: /Thanh toán khi nhận hàng \(COD\)/ }),
      sepay,
    ]);
    fireEvent.click(sepay);
    await openOrderReview();
    fireEvent.click(screen.getByRole("button", { name: /Đặt hàng ·/ }));
    fireEvent.click(await screen.findByRole("button", { name: "Thử lại" }));

    expect(await screen.findByRole("heading", { name: /Đơn #0186BC2B/ })).toBeInTheDocument();
    expect(place).toHaveBeenCalledTimes(2);
    const [body, key] = place.mock.calls[0];
    expect(body.paymentMethod).toBe("SEPAY");
    expect(key).toBe(uuid);
    expect(place).toHaveBeenLastCalledWith(body, uuid);
    expect(preview).toHaveBeenCalledTimes(1);
    expect(window.location.pathname).toBe(`/account/orders/${recoveredOrder.orderId}`);
  } finally {
    if (originalCrypto) Object.defineProperty(window, "crypto", originalCrypto);
    else delete window.crypto;
  }
});

test("builder: chọn CPU qua drawer", async () => {
  await loginAs("customer@smartpc.vn", "Customer@123");
  await screen.findByText(/Demo Customer/, {}, { timeout: 5000 });
  window.history.pushState({}, "", "/builder");
  fireEvent.popState(window);
  fireEvent.click(await screen.findByRole("button", { name: /Chọn CPU/ }, { timeout: 5000 }));
  const drawer = await screen.findByRole("dialog", { name: "Chọn CPU" });
  fireEvent.click(within(drawer).getAllByRole("button", { name: "Chọn" })[0]);
  await waitFor(() => expect(screen.queryByRole("dialog", { name: "Chọn CPU" })).not.toBeInTheDocument());
  expect(await screen.findByText(/Đã chọn/, {}, { timeout: 5000 })).toBeInTheDocument();
});

test("AI build tạo cấu hình từ prompt", async () => {
  renderAt("/builder/ai?prompt=" + encodeURIComponent("PC gaming 25 triệu thích AMD"));
  fireEvent.click(await screen.findByRole("button", { name: "Xác nhận & tạo build" }, { timeout: 5000 }));
  expect(await screen.findByText("Vì sao chọn vậy?", {}, { timeout: 8000 })).toBeInTheDocument();
});

test("AI build nhận prompt khi scrollIntoView trả về Promise", async () => {
  Element.prototype.scrollIntoView.mockResolvedValue(undefined);
  renderAt("/builder/ai");

  const input = await screen.findByPlaceholderText(/Nhập thêm yêu cầu/);
  fireEvent.change(input, { target: { value: "PC gaming 25 triệu thích AMD" } });
  fireEvent.click(screen.getByRole("button", { name: "Gửi" }));

  expect(await screen.findByRole("button", { name: "Xác nhận & tạo build" }, { timeout: 5000 })).toBeInTheDocument();
  expect(Element.prototype.scrollIntoView).toHaveBeenCalledWith({ behavior: "smooth", block: "end" });
});

test("admin: owner thấy dashboard, đơn hàng, sản phẩm", async () => {
  await loginAs("admin@smartpc.vn", "Admin@123");
  expect(await screen.findByRole("heading", { name: "Dashboard" }, { timeout: 5000 })).toBeInTheDocument();
  fireEvent.click(screen.getAllByText("Sản phẩm")[0]);
  expect(await screen.findByRole("heading", { name: "Sản phẩm" }, { timeout: 5000 })).toBeInTheDocument();
  fireEvent.click(screen.getAllByText("Đơn hàng")[0]);
  expect(await screen.findByRole("heading", { name: "Đơn hàng" }, { timeout: 5000 })).toBeInTheDocument();
});

test("route admin chặn khách chưa đăng nhập", async () => {
  renderAt("/admin");
  expect(await screen.findByRole("heading", { name: "Đăng nhập" }, { timeout: 5000 })).toBeInTheDocument();
});
