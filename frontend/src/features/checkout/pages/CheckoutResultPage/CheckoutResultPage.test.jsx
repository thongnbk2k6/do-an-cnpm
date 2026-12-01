import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { orderApi } from "../../../../api/orderApi";
import { ToastProvider } from "../../../../components/ui/Toast/ToastContext";
import OrderDetailPage from "../../../orders/pages/OrderDetailPage/OrderDetailPage";
import CheckoutResultPage from "./CheckoutResultPage";

const order = {
  orderId: "example-order",
  paymentMethod: "SEPAY",
  total: 100000,
  createdAt: "2026-11-01T00:00:00Z",
  shippingAddress: { recipientName: "Người mua", phone: "0901234567", street: "Test", ward: "Test", province: "Test" },
  items: [],
};

function renderResult(returnReason) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const { unmount } = render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/checkout/result/example-order?sepay=${returnReason}`]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <ToastProvider>
          <Routes>
            <Route path="/checkout/result/:orderId" element={<CheckoutResultPage />} />
            <Route path="/account/orders/:orderId" element={<OrderDetailPage />} />
          </Routes>
        </ToastProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return () => {
    unmount();
    client.clear();
    jest.restoreAllMocks();
    jest.useRealTimers();
  };
}

test("redirect thành công vẫn hiện chờ cho tới khi backend xác nhận đã thu tiền", async () => {
  jest.useFakeTimers();
  const get = jest.spyOn(orderApi, "get")
    .mockResolvedValueOnce({ ...order, status: "PENDING_PAYMENT", payment: { status: "PENDING", appliedToOrder: false } })
    .mockResolvedValue({ ...order, status: "CONFIRMED", payment: { status: "SUCCESS", appliedToOrder: true } });
  const dispose = renderResult("success");
  try {
    expect(await screen.findByRole("heading", { name: "Đang chờ xác nhận thanh toán" })).toBeInTheDocument();
    expect(screen.queryByText(/Đã thanh toán/)).not.toBeInTheDocument();

    await act(async () => jest.advanceTimersByTime(3000));
    expect(await screen.findByText(/Đã thanh toán/)).toBeInTheDocument();
    expect(get).toHaveBeenCalledTimes(2);

    await act(async () => jest.advanceTimersByTime(6000));
    expect(get).toHaveBeenCalledTimes(2);
  } finally {
    dispose();
  }
});

test("làm mới trạng thái trên trang kết quả và quản lý thanh toán trong chi tiết đơn", async () => {
  const pending = {
    ...order, status: "PENDING_PAYMENT", reservedUntil: new Date(Date.now() + 900_000).toISOString(),
    payment: { paymentId: "attempt-one", status: "PENDING", appliedToOrder: false },
  };
  const get = jest.spyOn(orderApi, "get").mockResolvedValue(pending);
  const retry = jest.spyOn(orderApi, "retryPayment").mockResolvedValue({
    paymentId: "attempt-two",
    checkout: { action: "https://pay-sandbox.sepay.vn/v1/checkout/init", fields: [{ name: "signature", value: "test" }] },
  });
  const submit = jest.spyOn(HTMLFormElement.prototype, "submit").mockImplementation(function () {
    this.remove();
  });
  const cancel = jest.spyOn(orderApi, "requestCancel").mockResolvedValue({ ...pending, status: "CANCELLED" });
  const dispose = renderResult("cancel");
  try {
    expect(await screen.findByText("Bạn đã rời trang thanh toán")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Chờ thanh toán" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Thanh toán lại" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Hủy đơn" })).not.toBeInTheDocument();

    const refresh = screen.getByRole("button", { name: "Làm mới trạng thái thanh toán" });
    expect(refresh).toHaveTextContent(/^$/);
    fireEvent.click(refresh);
    await waitFor(() => expect(get).toHaveBeenCalledTimes(2));

    fireEvent.click(screen.getByRole("link", { name: "Xem đơn hàng" }));
    expect(await screen.findByRole("heading", { name: "Đơn #EXAMPLE-" })).toBeInTheDocument();

    const detailRefresh = screen.getByRole("button", { name: "Làm mới trạng thái thanh toán" });
    expect(detailRefresh).toHaveTextContent(/^$/);
    await waitFor(() => expect(detailRefresh).toBeEnabled());
    const callsBeforeRefresh = get.mock.calls.length;
    fireEvent.click(detailRefresh);
    await waitFor(() => expect(get).toHaveBeenCalledTimes(callsBeforeRefresh + 1));

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán lại" }));
    await waitFor(() => expect(submit).toHaveBeenCalledTimes(1));
    expect(retry).toHaveBeenCalledWith("example-order", "attempt-one");

    const cancelButton = screen.getByRole("button", { name: "Hủy đơn" });
    await waitFor(() => expect(cancelButton).toBeEnabled());
    fireEvent.click(cancelButton);
    fireEvent.click(screen.getByRole("button", { name: "Xác nhận hủy đơn" }));
    expect(await screen.findByText("Đơn hàng đã hủy")).toBeInTheDocument();
    expect(cancel).toHaveBeenCalledWith("example-order", undefined);
    expect(screen.queryByRole("button", { name: "Thanh toán lại" })).not.toBeInTheDocument();
  } finally {
    dispose();
  }
});

test("tắt thao tác ngay khi hết hạn giữ hàng dù job backend chưa đóng đơn", async () => {
  jest.useFakeTimers();
  jest.spyOn(orderApi, "get").mockResolvedValue({
    ...order, status: "PENDING_PAYMENT", reservedUntil: new Date(Date.now() + 6000).toISOString(),
    payment: { paymentId: "attempt-one", status: "PENDING", appliedToOrder: false },
  });
  const dispose = renderResult("cancel");
  try {
    expect(await screen.findByRole("button", { name: "Làm mới trạng thái thanh toán" })).toBeInTheDocument();
    await act(async () => jest.advanceTimersByTime(6000));
    expect(screen.getByRole("heading", { name: "Đã hết hạn thanh toán" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Làm mới trạng thái thanh toán" })).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Đặt đơn mới" })).toBeInTheDocument();
  } finally {
    dispose();
  }
});
