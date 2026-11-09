import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Link, Route, Routes } from "react-router-dom";
import App from "./App";
import RouteErrorBoundary from "./RouteErrorBoundary";
import { resetMockDb } from "../api/mocks/mockServer";
import { tokenStore } from "../api/tokenStore";

beforeEach(() => {
  localStorage.clear();
  sessionStorage.clear();
  tokenStore.clear();
  resetMockDb();
  window.scrollTo = jest.fn();
  window.history.replaceState({}, "", "/");
});

test("chuyển từ trang chủ sang trang sản phẩm không cần tải lại", async () => {
  render(<App />);
  const link = (await screen.findAllByRole("link", { name: "Intel Core i5-14400F" }))[0];
  fireEvent.click(link);
  expect(await screen.findByRole("heading", { name: "Intel Core i5-14400F" })).toBeInTheDocument();
  expect(window.location.pathname).toBe("/products/10000000-0000-0000-0000-000000000001");
});

test("hiện hướng dẫn khi màn hình lỗi và phục hồi khi chuyển trang", () => {
  const log = jest.spyOn(console, "error").mockImplementation(() => {});
  const Broken = () => { throw new Error("chunk failed"); };
  try {
    render(<MemoryRouter initialEntries={["/broken"]}><Link to="/ok">Trang khác</Link><RouteErrorBoundary><Routes><Route path="/broken" element={<Broken />} /><Route path="/ok" element={<h1>Trang khác đã tải</h1>} /></Routes></RouteErrorBoundary></MemoryRouter>);
    expect(screen.getByRole("alert")).toHaveTextContent("Không thể tải trang");
    fireEvent.click(screen.getByRole("link", { name: "Trang khác" }));
    expect(screen.getByRole("heading", { name: "Trang khác đã tải" })).toBeInTheDocument();
  } finally {
    log.mockRestore();
  }
});
