export const phases = {
  DRAFT: "Bản nháp", SCHEDULED: "Sắp diễn ra", LIVE: "Đang diễn ra", ENDED: "Đã kết thúc", CANCELLED: "Đã hủy",
};

export function localTime(iso) {
  if (!iso) return "";
  return new Date(new Date(iso).getTime() + 7 * 3600000).toISOString().slice(0, 16);
}

export function instant(value) {
  if (!value) return null;
  const date = new Date(value + "+07:00");
  return Number.isFinite(date.getTime()) ? date.toISOString() : null;
}

export function when(iso) {
  return iso ? new Date(iso).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh",
    dateStyle: "short", timeStyle: "short" }) : "—";
}

export function lineError(row) {
  if (!row.active) return "Sản phẩm đã ngừng bán.";
  if (!Number.isSafeInteger(+row.salePrice) || +row.salePrice < 1 || +row.salePrice >= row.originalPrice)
    return "Giá sale phải là số nguyên dương và thấp hơn giá gốc.";
  if (!Number.isSafeInteger(+row.quota) || +row.quota < 1) return "Số suất phải là số nguyên dương.";
  if (!Number.isSafeInteger(+row.perCustomerLimit) || +row.perCustomerLimit < 1 || +row.perCustomerLimit > +row.quota)
    return "Giới hạn mỗi khách phải là số nguyên từ 1 đến số suất.";
  return "";
}

export function fromPercent(price, percent) {
  return percent === "" ? "" : Math.round(price * (1 - Number(percent) / 100));
}

export function draftBody(form, items, saved) {
  // Giữ cả giây của lịch cũ khi người dùng chỉ chỉnh thông tin khác.
  const time = key => saved && localTime(saved[key]) === form[key] ? saved[key] : instant(form[key]);
  return { ...form, name: form.name.trim(), startsAt: time("startsAt"), endsAt: time("endsAt"),
    themeColor: form.themeColor || null,
    items: items.map(({ productId, salePrice, quota, perCustomerLimit }) => ({
      productId, salePrice: +salePrice, quota: +quota, perCustomerLimit: +perCustomerLimit,
    })) };
}
