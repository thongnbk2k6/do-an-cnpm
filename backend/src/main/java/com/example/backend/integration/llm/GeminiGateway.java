package com.example.backend.integration.llm;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "gemini")
public class GeminiGateway implements LlmGateway {
    private final RestClient client;
    private final String apiKey;
    private final String model;

    public GeminiGateway(@Value("${llm.gemini.api-key}") String apiKey,
                         @Value("${llm.gemini.model:gemini-3.1-flash-lite}") String model,
                         @Value("${llm.timeout-ms:10000}") int timeoutMs) {
        this.client = LlmHttp.client("https://generativelanguage.googleapis.com/v1beta", timeoutMs);
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String completeJson(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0));
        try {
            Map<?, ?> res = client.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return LlmHttp.textAt(res, "candidates", 0, "content", "parts", 0, "text");
        } catch (RestClientException e) {          // gồm cả timeout và HTTP 4xx/5xx
            throw new LlmException("Gemini call failed (model " + model + "): " + LlmHttp.describe(e), e);
        }
    }
}
