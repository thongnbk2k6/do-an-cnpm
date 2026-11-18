import { useSyncExternalStore } from "react";

/** Danh sách so sánh (tối đa 4 sản phẩm, cùng category) — lưu localStorage. */
const KEY = "smartpc-compare";
export const MAX_COMPARE = 4;
const listeners = new Set();

function read() {
  try {
    return JSON.parse(localStorage.getItem(KEY) || "[]");
  } catch {
    return [];
  }
}
let items = read();

function write(next) {
  items = next;
  try {
    localStorage.setItem(KEY, JSON.stringify(items));
  } catch {
    /* ignore */
  }
  listeners.forEach((l) => l());
}

export const compareStore = {
  /** item: {id, name, category} */
  toggle(product) {
    if (items.some((i) => i.id === product.id)) {
      write(items.filter((i) => i.id !== product.id));
      return "removed";
    }
    if (items.length && items[0].category !== product.category) return "category-mismatch";
    if (items.length >= MAX_COMPARE) return "full";
    write([...items, { id: product.id, name: product.name, category: product.category, imageUrl: product.imageUrl }]);
    return "added";
  },
  remove: (id) => write(items.filter((i) => i.id !== id)),
  clear: () => write([]),
};

export function useCompare() {
  return useSyncExternalStore(
    (cb) => {
      listeners.add(cb);
      return () => listeners.delete(cb);
    },
    () => items
  );
}
