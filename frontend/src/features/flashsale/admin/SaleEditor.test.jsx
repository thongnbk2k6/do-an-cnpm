import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { ToastProvider } from "../../../components/ui/Toast/ToastContext";
import { adminApi } from "../../../api/adminApi";
import { http } from "../../../api/httpClient";
import SaleEditor from "./SaleEditor";

jest.mock("../../../api/adminApi", () => ({ adminApi: { listAllProducts: jest.fn() } }));
jest.mock("../../../api/httpClient", () => ({ http: { get: jest.fn(), post: jest.fn() } }));

test("chọn sản phẩm theo SKU, sửa mức giảm và xác nhận trước khi công bố", async () => {
  adminApi.listAllProducts.mockResolvedValue({ items: [
    { id: "cpu", name: "Bộ xử lý", sku: "CPU-01", price: 1000000, availableQuantity: 3, active: true },
    { id: "ram", name: "Bộ nhớ", sku: "RAM-01", price: 500000, availableQuantity: 4, active: true },
  ] });
  http.get.mockResolvedValue([]);
  http.post.mockResolvedValue({ campaign: { id: "chien-dich" } });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<MemoryRouter><QueryClientProvider client={client}><ToastProvider><SaleEditor /></ToastProvider></QueryClientProvider></MemoryRouter>);
  fireEvent.change(screen.getByLabelText("Tên chiến dịch"), { target: { value: "Ưu đãi CPU" } });
  fireEvent.click(screen.getByRole("button", { name: "Chọn sản phẩm" }));
  const picker = within(screen.getByRole("dialog"));
  await picker.findByText("CPU-01");
  fireEvent.change(picker.getByLabelText("Tìm theo tên hoặc SKU"), { target: { value: "CPU-01" } });
  expect(picker.queryByText("RAM-01")).toBeNull();
  fireEvent.click(picker.getByRole("checkbox"));
  fireEvent.click(picker.getByRole("button", { name: "Thêm 1 sản phẩm" }));
  fireEvent.change(screen.getByLabelText("Giảm (%) CPU-01"), { target: { value: "20" } });
  fireEvent.change(screen.getByLabelText("Số suất CPU-01"), { target: { value: "5" } });
  expect(screen.getByText("Số suất vượt tồn kho.")).toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: "Công bố" }));
  expect(http.post).not.toHaveBeenCalled();
  fireEvent.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Xác nhận công bố" }));
  await waitFor(() => expect(http.post).toHaveBeenCalledTimes(2));
  expect(http.post).toHaveBeenNthCalledWith(1, "/admin/flash-sales", expect.objectContaining({
    name: "Ưu đãi CPU", items: [{ productId: "cpu", salePrice: 800000, quota: 5, perCustomerLimit: 1 }],
  }));
  expect(http.post).toHaveBeenNthCalledWith(2, "/admin/flash-sales/chien-dich/publish");
});
