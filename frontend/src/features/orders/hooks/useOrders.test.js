import { TIMELINE, canCancel, timelineIndex, timelineTime } from "./useOrders";
import { ORDER_STATUS } from "../../../utils/constants";

test("mỗi trạng thái giao hàng nằm đúng bước trên timeline", () => {
  expect(TIMELINE[timelineIndex("PROCESSING")]).toBe("Đang chuẩn bị");
  expect(TIMELINE[timelineIndex("READY_TO_SHIP")]).toBe("Chờ lấy hàng");
  expect(TIMELINE[timelineIndex("SHIPPING")]).toBe("Đang giao");
  expect(TIMELINE[timelineIndex("DELIVERY_FAILED")]).toBe("Đang giao");
  expect(TIMELINE[timelineIndex("DELIVERED")]).toBe("Đã giao");
  expect(TIMELINE[timelineIndex("COMPLETED")]).toBe("Hoàn thành");
  expect(timelineIndex("UNKNOWN")).toBe(0);
});

test("timeline lấy mốc thời gian từ vận đơn và đơn hàng", () => {
  const order = {
    createdAt: "2026-12-01T01:00:00Z",
    shipment: { shippedAt: "2026-12-02T01:00:00Z" },
    deliveredAt: "2026-12-03T01:00:00Z",
    completedAt: "2026-12-04T01:00:00Z",
  };
  expect(timelineTime(order, 0)).toBe(order.createdAt);
  expect(timelineTime(order, timelineIndex("SHIPPING"))).toBe(order.shipment.shippedAt);
  expect(timelineTime(order, timelineIndex("DELIVERED"))).toBe(order.deliveredAt);
  expect(timelineTime(order, timelineIndex("COMPLETED"))).toBe(order.completedAt);
  expect(timelineTime({ createdAt: order.createdAt }, timelineIndex("SHIPPING"))).toBeNull();
});

test("khách chỉ hủy được trước khi có vận đơn", () => {
  expect(canCancel("CONFIRMED")).toBe(true);
  expect(canCancel("PROCESSING")).toBe(true);
  ["READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED", "DELIVERED", "COMPLETED", "RETURNED"].forEach((s) =>
    expect(canCancel(s)).toBe(false));
});

test("mọi OrderStatus của backend đều có nhãn", () => {
  const backendStatuses = ["CONFIRMED", "PROCESSING", "ON_HOLD", "CANCEL_REQUESTED", "CANCELLED", "PENDING_PAYMENT",
    "REFUND_PENDING", "REFUNDED", "READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED", "DELIVERED", "COMPLETED", "RETURNED"];
  backendStatuses.forEach((s) => expect(ORDER_STATUS[s]?.label).toBeTruthy());
  expect(ORDER_STATUS.PROCESSING.label).not.toBe("Đang giao");
});
