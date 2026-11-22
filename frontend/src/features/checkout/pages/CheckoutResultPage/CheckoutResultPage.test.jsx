import { act, render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { orderApi } from "../../../../api/orderApi";
import CheckoutResultPage from "./CheckoutResultPage";

test("redirect thành công vẫn hiện chờ cho tới khi backend xác nhận đã thu tiền", async () => {
  jest.useFakeTimers();
  const order = {
    orderId: "example-order",
    paymentMethod: "SEPAY",
    total: 100000,
    createdAt: "2026-11-01T00:00:00Z",
    shippingAddress: { recipientName: "Người mua", phone: "0901234567", street: "Test", ward: "Test", province: "Test" },
    items: [],
  };
  const get = jest.spyOn(orderApi, "get")
    .mockResolvedValueOnce({ ...order, status: "PENDING_PAYMENT", payment: { status: "PENDING", appliedToOrder: false } })
    .mockResolvedValue({ ...order, status: "CONFIRMED", payment: { status: "SUCCESS", appliedToOrder: true } });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const { unmount } = render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={["/checkout/result/example-order?sepay=success"]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <Routes><Route path="/checkout/result/:orderId" element={<CheckoutResultPage />} /></Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  try {
    expect(await screen.findByRole("heading", { name: "Đang chờ xác nhận thanh toán" })).toBeInTheDocument();
    expect(screen.queryByText(/Đã thanh toán/)).not.toBeInTheDocument();

    await act(async () => jest.advanceTimersByTime(3000));
    expect(await screen.findByText(/Đã thanh toán/)).toBeInTheDocument();
    expect(get).toHaveBeenCalledTimes(2);

    await act(async () => jest.advanceTimersByTime(6000));
    expect(get).toHaveBeenCalledTimes(2);
  } finally {
    unmount();
    client.clear();
    get.mockRestore();
    jest.useRealTimers();
  }
});
