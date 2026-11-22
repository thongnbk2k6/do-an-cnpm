package com.example.backend.integration.llm;

/** Cổng gọi LLM. Chỉ dùng để trích ràng buộc; output luôn được validate lại ở service. */
public interface LlmGateway {
    /**
     * @return chuỗi JSON thô do LLM sinh ra
     * @throws LlmException khi lỗi mạng, quá thời gian, hoặc response không đúng cấu trúc
     */
    String completeJson(String systemPrompt, String userPrompt);
}
