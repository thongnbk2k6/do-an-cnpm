test("giữ Idempotency-Key khi gửi lại checkout sau khi làm mới access token", async () => {
  const useMock = process.env.REACT_APP_USE_MOCK;
  const fetch = window.fetch;
  process.env.REACT_APP_USE_MOCK = "false";
  let orderApi;
  let tokenStore;
  jest.isolateModules(() => {
    ({ orderApi } = require("./orderApi"));
    ({ tokenStore } = require("./tokenStore"));
  });
  tokenStore.set({ accessToken: "expired", refreshToken: "refresh" });
  const fetchMock = jest.fn()
    .mockResolvedValueOnce({ status: 401, json: async () => ({}) })
    .mockResolvedValueOnce({ status: 200, json: async () => ({ accessToken: "renewed", refreshToken: "new-refresh" }) })
    .mockResolvedValueOnce({ status: 201, json: async () => ({ orderId: "existing-order" }) });
  window.fetch = fetchMock;

  try {
    const key = "ec16cb64-d06c-4818-bd47-d91f1cdcb351";
    await expect(orderApi.place({ paymentMethod: "SEPAY" }, key)).resolves.toEqual({ orderId: "existing-order" });
    const [, firstOrder] = fetchMock.mock.calls[0];
    const [refreshUrl] = fetchMock.mock.calls[1];
    const [, retriedOrder] = fetchMock.mock.calls[2];
    expect(refreshUrl).toMatch(/\/auth\/refresh$/);
    expect(firstOrder.headers.get("Idempotency-Key")).toBe(key);
    expect(retriedOrder.headers.get("Idempotency-Key")).toBe(key);
    expect(retriedOrder.body).toBe(firstOrder.body);
    expect(retriedOrder.headers.get("Authorization")).toBe("Bearer renewed");
  } finally {
    window.fetch = fetch;
    process.env.REACT_APP_USE_MOCK = useMock;
    tokenStore.clear();
  }
});
