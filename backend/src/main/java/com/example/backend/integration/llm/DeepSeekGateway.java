package com.example.backend.integration.llm;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "deepseek")
public class DeepSeekGateway implements LlmGateway {
    private final RestClient client;
    private final String apiKey;
    private final String model;

    public DeepSeekGateway(@Value("${llm.deepseek.api-key}") String apiKey,
                           @Value("${llm.deepseek.model:deepseek-chat}") String model,
                           @Value("${llm.timeout-ms:10000}") int timeoutMs) {
        this.client = LlmHttp.client("https://api.deepseek.com", timeoutMs);
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String completeJson(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));
        try {
            Map<?, ?> res = client.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return LlmHttp.textAt(res, "choices", 0, "message", "content");
        } catch (RestClientException e) {
            throw new LlmException("DeepSeek call failed (model " + model + "): " + LlmHttp.describe(e), e);
        }
    }
}
