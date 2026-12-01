package com.example.backend.dto.ai;

import java.util.List;
import java.util.UUID;

/**
 * Build do AI đề xuất (FR-AI-03..05).
 *
 * @param items     linh kiện đã chọn, kèm lý do
 * @param total     tổng giá theo giá catalog hiện tại
 * @param budget    ngân sách mục tiêu
 * @param valid     true khi build đủ linh kiện, không còn cảnh báo tương thích và nằm trong ngân sách
 * @param issues    kết quả kiểm tra tương thích khác PASS (WARNING, hoặc UNKNOWN khi thiếu thông số)
 * @param tradeOffs các đánh đổi thuật toán đã làm
 * @param unmet     ràng buộc không đáp ứng được (AI-10)
 * @param summary   một câu tóm tắt cấu hình
 */
public record AiBuildResponse(
        List<Item> items,
        long total,
        long budget,
        boolean valid,
        List<Issue> issues,
        List<String> tradeOffs,
        List<String> unmet,
        String summary
) {
    public record Item(UUID productId, String category, String name,
                       long price, int quantity, String reason) {}

    public record Issue(String rule, String status, String message) {}
}
