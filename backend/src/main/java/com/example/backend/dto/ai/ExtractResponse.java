package com.example.backend.dto.ai;

import java.util.List;

/**
 * Response của POST /ai/constraints.
 *
 * @param status      trạng thái xử lý
 * @param constraints ràng buộc sau khi ghép với lượt trước
 * @param missing     trường bắt buộc còn thiếu (chỉ có khi NEEDS_INFO)
 * @param question    câu AI hỏi lại (chỉ có khi NEEDS_INFO)
 * @param prompt      câu gốc, trả lại để FE điền sẵn Guided Form khi FALLBACK
 */
public record ExtractResponse(
        Status status,
        AiConstraints constraints,
        List<String> missing,
        String question,
        String prompt
) {
    public enum Status {
        /** Đủ thông tin, chờ khách xác nhận bảng "Yêu cầu đã hiểu". */
        NEEDS_CONFIRMATION,
        /** Thiếu ngân sách hoặc mục đích, AI hỏi lại. */
        NEEDS_INFO,
        /** LLM lỗi / quá 10 giây / JSON sai: FE mở Guided Form. */
        FALLBACK
    }

    public static ExtractResponse confirm(AiConstraints c, String prompt) {
        return new ExtractResponse(Status.NEEDS_CONFIRMATION, c, List.of(), null, prompt);
    }

    public static ExtractResponse needsInfo(AiConstraints c, String question, String prompt) {
        return new ExtractResponse(Status.NEEDS_INFO, c, c.missing(), question, prompt);
    }

    public static ExtractResponse fallback(AiConstraints previous, String prompt) {
        return new ExtractResponse(Status.FALLBACK, previous, List.of(), null, prompt);
    }
}
