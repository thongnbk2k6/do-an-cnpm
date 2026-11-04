package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import java.util.Map;
import java.util.UUID;

/** Linh kiện trong golden case; spec là chuỗi thô như cách Catalog lưu trữ. */
public record ComponentInput(UUID productId, ProductCategory category, String name, int quantity,
                             Map<String, String> specs) {
}
