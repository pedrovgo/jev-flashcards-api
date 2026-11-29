package com.vgo.flashcards.openrouter.deepseek;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class DeepSeekChatClient {
    private static final String CHAT_URL = "https://openrouter.ai/api/v1/chat/completions";

    private final RestClient restClient;
    private final String apiKey;

    public DeepSeekChatClient(@Value("${openrouter.api-key:}") String apiKey) {
        this.restClient = RestClient.create();
        this.apiKey = apiKey;
    }

    public DeepSeekChatResponse chat(DeepSeekChatRequest request) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OpenRouter API key is not configured. Set OPENROUTER_API_KEY."
            );
        }

        return restClient.post()
                .uri(CHAT_URL)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(DeepSeekChatResponse.class);
    }
}
