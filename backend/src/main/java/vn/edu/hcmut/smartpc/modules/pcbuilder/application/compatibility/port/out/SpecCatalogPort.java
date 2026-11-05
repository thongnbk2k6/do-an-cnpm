package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.util.Set;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

/** Cung cấp các khóa thông số mà Catalog định nghĩa cho một danh mục linh kiện. */
public interface SpecCatalogPort {

    Set<String> definedKeys(ProductCategory category);
}
