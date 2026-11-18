/** Lưu session đăng nhập ({accessToken, refreshToken, expiresIn, user}) trong sessionStorage. */
const KEY = "smartpc-auth";
const listeners = new Set();

function read() {
  try {
    return JSON.parse(sessionStorage.getItem(KEY) || "null");
  } catch {
    return null;
  }
}

let current = read();

export const tokenStore = {
  get: () => current,
  set(session) {
    current = session;
    try {
      sessionStorage.setItem(KEY, JSON.stringify(session));
    } catch {
      /* ignore */
    }
    listeners.forEach((fn) => fn(current));
  },
  clear() {
    current = null;
    try {
      sessionStorage.removeItem(KEY);
    } catch {
      /* ignore */
    }
    listeners.forEach((fn) => fn(current));
  },
  subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
  },
};
