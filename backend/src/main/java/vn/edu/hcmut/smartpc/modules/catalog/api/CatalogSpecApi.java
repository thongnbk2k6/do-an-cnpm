package vn.edu.hcmut.smartpc.modules.catalog.api;

import java.util.Set;

/** Bề mặt truy vấn khóa thông số được Catalog công khai cho các module khác. */
public interface CatalogSpecApi {

    /** Trả về các khóa thông số đã khai báo cho mã danh mục linh kiện. */
    Set<String> definedSpecKeys(String categoryCode);
}
