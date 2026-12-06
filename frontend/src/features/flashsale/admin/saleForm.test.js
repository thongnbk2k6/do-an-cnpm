import { draftBody, fromPercent, instant, lineError, localTime } from "./saleForm";

const start = "2026-12-31T17:05:38.123Z";
const row = { productId: "p1", active: true, originalPrice: 1000, salePrice: "800", quota: "5", perCustomerLimit: "2" };

test("lịch nhập theo giờ Việt Nam kể cả khi đổi năm", () => {
  expect(localTime(start)).toBe("2027-01-01T00:05");
  expect(instant("2027-01-01T00:05")).toBe("2026-12-31T17:05:00.000Z");
});

test("sửa nháp giữ độ chính xác của mốc giờ cũ và chỉ gửi trường sản phẩm cần lưu", () => {
  const form = { name: " Sale ", startsAt: localTime(start), endsAt: "2027-01-02T00:05", themeColor: "" };
  const result = draftBody(form, [row], { startsAt: start, endsAt: start });
  expect(result).toMatchObject({ name: "Sale", startsAt: start, endsAt: "2027-01-01T17:05:00.000Z", themeColor: null });
  expect(result.items).toEqual([{ productId: "p1", salePrice: 800, quota: 5, perCustomerLimit: 2 }]);
});

test("số suất vượt tồn kho vẫn có thể lưu, giá sai hoặc giới hạn vượt số suất bị chặn", () => {
  expect(lineError({ ...row, stock: 1 })).toBe("");
  expect(lineError({ ...row, salePrice: 1000 })).toBeTruthy();
  expect(lineError({ ...row, perCustomerLimit: 6 })).toBeTruthy();
  expect(lineError({ ...row, quota: 1.5 })).toBeTruthy();
  expect(fromPercent(999, 15)).toBe(849);
});
