import { http } from "./httpClient";
import { withProductImages } from "../utils/productImages";

/** FlashSaleController — /api/v1/flash-sales */
export const flashSaleApi = {
  /**
   * Chiến dịch đang diễn ra, hoặc null (backend trả 204) nếu không có.
   * -> {id, name, startsAt, endsAt, badgeText, bannerTitle, bannerSubtitle, bannerImageUrl, themeColor,
   *     products: ProductResponse[] (mỗi sản phẩm có flashSale)}
   */
  current: () =>
    http.get("/flash-sales/current", { auth: false }).then((sale) =>
      sale ? { ...sale, products: withProductImages({ items: sale.products || [] }).items } : null
    ),
};
