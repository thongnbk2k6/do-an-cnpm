const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '');

export class ApiError extends Error {
  constructor(status, payload) {
    super(payload?.message || `HTTP ${status}`);
    this.name = 'ApiError';
    this.status = status;
    this.code = payload?.code;
    this.details = payload?.details;
  }
}

// No token storage or refresh strategy is assumed here. Auth is a future task.
export async function apiRequest(path, { method = 'GET', body, headers = {}, signal } = {}) {
  if (!path.startsWith('/') || path.startsWith('//')) {
    throw new TypeError('API path must start with a single slash.');
  }
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: { Accept: 'application/json', ...(body === undefined ? {} : { 'Content-Type': 'application/json' }), ...headers },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal,
  });
  const payload = response.status === 204 ? null : (
    response.headers.get('content-type')?.includes('json') ? await response.json() : await response.text()
  );
  if (!response.ok) throw new ApiError(response.status, payload);
  return payload;
}
