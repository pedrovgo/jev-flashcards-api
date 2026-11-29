package com.vgo.flashcards.openrouter.deepseek;

import java.util.List;

public record DeepSeekChatRequest(
        String model,
        List<DeepSeekMessage> messages
) {
}
