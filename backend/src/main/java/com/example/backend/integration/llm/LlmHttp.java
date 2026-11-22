package com.example.backend.integration.llm;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

final class LlmHttp {
    private LlmHttp() {}

    static RestClient client(String baseUrl, int timeoutMs) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));   // NFR-03: 10 giây
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /**
     * Mô tả ngắn lý do gọi LLM thất bại để ghi log: mã HTTP + body lỗi của provider (vd. 404 model không tồn tại),
     * hoặc message gốc nếu là timeout / lỗi mạng. Không chứa API key (key chỉ nằm trong header request).
     */
    static String describe(RestClientException e) {
        if (e instanceof RestClientResponseException r) {
            String body = r.getResponseBodyAsString().replaceAll("\\s+", " ").trim();
            if (body.length() > 300) body = body.substring(0, 300) + "…";
            return "HTTP " + r.getStatusCode().value() + " " + body;
        }
        Throwable root = e;
        while (root.getCause() != null) root = root.getCause();
        return root.getClass().getSimpleName() + ": " + root.getMessage();
    }

    /** Đi theo đường dẫn key/index trong Map/List do Jackson parse ra; sai cấu trúc thì ném LlmException. */
    static String textAt(Object root, Object... path) {
        Object cur = root;
        for (Object step : path) {
            if (step instanceof String key && cur instanceof Map<?, ?> map) cur = map.get(key);
            else if (step instanceof Integer i && cur instanceof List<?> list && i < list.size()) cur = list.get(i);
            else throw new LlmException("Unexpected LLM response structure");
        }
        if (cur instanceof String s && !s.isBlank()) return s;
        throw new LlmException("Empty LLM response");
    }
}
