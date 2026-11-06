package vn.edu.hcmut.smartpc.modules.catalog.adapter.out;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogProductApi;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogRecommendationApi;
import vn.edu.hcmut.smartpc.modules.catalog.api.ProductSnapshot;

@Repository
public class CatalogProductQueryAdapter implements CatalogProductApi, CatalogRecommendationApi {

    private static final String CATEGORY_CODE = """
            CASE upper(trim(c.name))
                WHEN 'MAINBOARD' THEN 'MOTHERBOARD'
                WHEN 'RAM' THEN 'MEMORY'
                WHEN 'VGA' THEN 'GPU'
                WHEN 'GRAPHICS CARD' THEN 'GPU'
                WHEN 'VIDEO CARD' THEN 'GPU'
                WHEN 'SSD' THEN 'STORAGE'
                WHEN 'HDD' THEN 'STORAGE'
                WHEN 'POWER SUPPLY' THEN 'PSU'
                WHEN 'PC CASE' THEN 'CASE'
                WHEN 'COMPUTER CASE' THEN 'CASE'
                WHEN 'CPU COOLER' THEN 'COOLER'
                ELSE upper(trim(c.name))
            END
            """;

    private static final String PRODUCT_QUERY = """
            SELECT p.id, %s AS category_code, p.name, p.brand, p.price, p.stock_quantity
            FROM product p
            JOIN category c ON c.id = p.category_id
            WHERE p.id IN (:productIds)
            ORDER BY p.id
            """.formatted(CATEGORY_CODE);

    private final NamedParameterJdbcTemplate jdbc;

    public CatalogProductQueryAdapter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProductSnapshot> findByIds(Collection<UUID> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource parameters = new MapSqlParameterSource("productIds", List.copyOf(productIds));
        Map<UUID, ProductBuilder> products = new LinkedHashMap<>();
        jdbc.query(PRODUCT_QUERY, parameters, result -> {
            UUID id = result.getObject("id", UUID.class);
            products.put(id, new ProductBuilder(id, result.getString("category_code"),
                    result.getString("name"), result.getLong("price"), result.getInt("stock_quantity"),
                    result.getString("brand")));
        });
        if (products.isEmpty()) {
            return List.of();
        }
        jdbc.query("SELECT product_id, spec_key, value FROM product_spec WHERE product_id IN (:productIds)",
                parameters, result -> {
                    UUID id = result.getObject("product_id", UUID.class);
                    ProductBuilder product = products.get(id);
                    if (product != null) {
                        product.specs.put(result.getString("spec_key"), result.getString("value"));
                    }
                });
        return products.values().stream().map(ProductBuilder::toSnapshot).toList();
    }

    @Override
    public List<ProductSnapshot> findAvailableAlternatives(String categoryCode, Collection<UUID> excludedProductIds,
                                                           int requiredQuantity, int limit) {
        if (requiredQuantity < 1 || limit < 1) {
            throw new IllegalArgumentException("Quantity and limit must be positive.");
        }
        String excludedClause = excludedProductIds.isEmpty() ? "" : "AND p.id NOT IN (:excludedProductIds)";
        String sql = """
                SELECT p.id
                FROM product p
                JOIN category c ON c.id = p.category_id
                WHERE %s = upper(:categoryCode)
                  AND p.stock_quantity >= :requiredQuantity
                """ + excludedClause + " ORDER BY p.price, p.id LIMIT :limit";
        sql = sql.formatted(CATEGORY_CODE);
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("categoryCode", categoryCode)
                .addValue("requiredQuantity", requiredQuantity)
                .addValue("limit", limit);
        if (!excludedProductIds.isEmpty()) {
            parameters.addValue("excludedProductIds", List.copyOf(excludedProductIds));
        }
        List<UUID> ids = jdbc.query(sql, parameters,
                (result, rowNum) -> result.getObject("id", UUID.class));
        return findByIds(ids);
    }

    @Override
    public List<ProductSnapshot> findRecommendationCandidates(Map<String, Long> categoryTargets, long budgetVnd,
                                                               int limitPerCategory) {
        if (categoryTargets.isEmpty() || categoryTargets.size() > 8 || budgetVnd < 1
                || limitPerCategory < 1 || limitPerCategory > 15) {
            throw new IllegalArgumentException("Invalid recommendation pool bounds.");
        }
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("budget", budgetVnd).addValue("limit", limitPerCategory);
        List<String> rows = new java.util.ArrayList<>();
        int index = 0;
        for (Map.Entry<String, Long> target : categoryTargets.entrySet()) {
            rows.add("(CAST(:category" + index + " AS text), CAST(:target" + index + " AS bigint))");
            parameters.addValue("category" + index, target.getKey()).addValue("target" + index, target.getValue());
            index++;
        }
        String sql = """
                WITH targets(category_code, target_price) AS (VALUES %s)
                SELECT id FROM (
                    SELECT p.id, row_number() OVER (
                        PARTITION BY t.category_code ORDER BY abs(p.price - t.target_price), p.id
                    ) AS position
                    FROM product p JOIN category c ON c.id = p.category_id
                    JOIN targets t ON t.category_code = %s
                    WHERE p.stock_quantity > 0 AND p.price <= :budget
                ) ranked WHERE position <= :limit ORDER BY id
                """.formatted(String.join(", ", rows), CATEGORY_CODE);
        return findByIds(jdbc.query(sql, parameters, (result, row) -> result.getObject("id", UUID.class)));
    }

    private static final class ProductBuilder {
        private final UUID id;
        private final String categoryCode;
        private final String name;
        private final long unitPriceVnd;
        private final int availableQuantity;
        private final String brand;
        private final Map<String, String> specs = new LinkedHashMap<>();

        private ProductBuilder(UUID id, String categoryCode, String name, long unitPriceVnd, int availableQuantity,
                               String brand) {
            this.id = id;
            this.categoryCode = categoryCode;
            this.name = name;
            this.unitPriceVnd = unitPriceVnd;
            this.availableQuantity = availableQuantity;
            this.brand = brand;
        }

        private ProductSnapshot toSnapshot() {
            return new ProductSnapshot(id, categoryCode, name, unitPriceVnd, availableQuantity, specs, brand);
        }
    }
}
