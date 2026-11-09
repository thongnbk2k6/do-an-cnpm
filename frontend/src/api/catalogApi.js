import { http } from "./httpClient";
import { fetchAllPages } from "./pagination";
import { withProductImage, withProductImages } from "../utils/productImages";

/** ProductController + CategoryController */
export const catalogApi = {
  /** -> [{id, code, name}] */
  listCategories: () => http.get("/categories", { auth: false }),
  /**
   * params: {keyword, category, brand, minPrice, maxPrice, inStock, page (0-based), size, sort:"price,asc"}
   * -> {items: ProductResponse[], page, size, totalItems}
   */
  listProducts: (params) => http.get("/products", { params, auth: false }).then(withProductImages),
  listAllProducts: (params) => fetchAllPages((pageParams) => http.get("/products", { params: pageParams, auth: false }), params).then(withProductImages),
  /** -> ProductResponse {id, sku, name, brand, description, price, availableQuantity, imageUrl, active, category, specifications} */
  getProduct: (id) => http.get(`/products/${id}`, { auth: false }).then(withProductImage),
};
