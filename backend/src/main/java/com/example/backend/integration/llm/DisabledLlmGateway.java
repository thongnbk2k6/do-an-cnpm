package com.example.backend.integration.llm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Không cấu hình LLM: mọi lời gọi thất bại, service trả FALLBACK (FR-AI-06). */
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "none", matchIfMissing = true)
public class DisabledLlmGateway implements LlmGateway {
    @Override
    public String completeJson(String systemPrompt, String userPrompt) {
        throw new LlmException("LLM provider is disabled");
    }
}
