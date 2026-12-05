/**
 * HTTP client dùng chung cho mọi request tới backend.
 * - baseURL: /api/v1 (CRA proxy chuyển sang http://localhost:8080 khi dev)
 * - tự gắn Bearer access token
 * - 401 -> thử refresh token một lần rồi gọi lại
 * - lỗi trả về ApiError { status, code, message, details }
 */
import { tokenStore } from "./tokenStore";
import { trackingStore } from "../features/crm/trackingStore";
import { mockFetch } from "./mocks/mockServer";

export const API_BASE = process.env.REACT_APP_API_BASE || "/api/v1";
/** true -> mọi request đi vào mock server trong trình duyệt (không cần backend). */
export const USE_MOCK = process.env.REACT_APP_USE_MOCK === "true";

function cleanParams(params = {}) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ""));
}

export class ApiError extends Error {
  constructor({ status, code, message, details }) {
    super(message || "Có lỗi xảy ra, vui lòng thử lại.");
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

let refreshPromise = null;

async function refreshTokens() {
  const session = tokenStore.get();
  if (!session?.refreshToken) throw new ApiError({ status: 401, message: "Phiên đăng nhập đã hết hạn." });
  if (!refreshPromise) {
    const call = USE_MOCK
      ? mockFetch("POST", "/auth/refresh", { body: { refreshToken: session.refreshToken } })
      : fetch(`${API_BASE}/auth/refresh`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ refreshToken: session.refreshToken }),
        }).then(async (res) => ({ status: res.status, data: await res.json().catch(() => null) }));
    refreshPromise = call
      .then(({ status, data }) => {
        if (status !== 200) throw new ApiError({ status, message: "Phiên đăng nhập đã hết hạn." });
        tokenStore.set(data);
        return data;
      })
      .catch((err) => {
        tokenStore.clear();
        throw err;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

function buildUrl(path, params) {
  const url = `${API_BASE}${path}`;
  if (!params) return url;
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === "") return;
    search.set(key, String(value));
  });
  const qs = search.toString();
  return qs ? `${url}?${qs}` : url;
}

async function request(method, path, { body, params, auth = true, retry = true, headers: requestHeaders } = {}) {
  const headers = new Headers(requestHeaders);
  if (body !== undefined) headers.set("Content-Type", "application/json");
  const session = tokenStore.get();
  if (auth && session?.accessToken) headers.set("Authorization", `Bearer ${session.accessToken}`);
  // CRM tracking: chỉ có id khi khách đã đồng ý ở banner cookie; backend dùng để ghi VIEWED/ADD_TO_CART...
  const anonymousId = trackingStore.getAnonymousId();
  if (anonymousId) headers.set("X-Anonymous-Id", anonymousId);

  let status;
  let data;
  if (USE_MOCK) {
    ({ status, data } = await mockFetch(method, path, { body, params: cleanParams(params), headers: Object.fromEntries(headers) }));
  } else {
    const res = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
    status = res.status;
    data = res.status === 204 ? null : await res.json().catch(() => null);
  }

  if (status === 401 && auth && retry && session?.refreshToken) {
    await refreshTokens();
    return request(method, path, { body, params, auth, retry: false, headers: requestHeaders });
  }

  if (status < 200 || status >= 300) {
    throw new ApiError({
      status,
      code: data?.code,
      message: data?.message || data?.detail || `Yêu cầu không thành công (${status}).`,
      details: data?.details,
    });
  }
  return data;
}

export const http = {
  get: (path, opts) => request("GET", path, opts),
  post: (path, body, opts) => request("POST", path, { ...opts, body }),
  put: (path, body, opts) => request("PUT", path, { ...opts, body }),
  patch: (path, body, opts) => request("PATCH", path, { ...opts, body }),
  delete: (path, opts) => request("DELETE", path, opts),
};
