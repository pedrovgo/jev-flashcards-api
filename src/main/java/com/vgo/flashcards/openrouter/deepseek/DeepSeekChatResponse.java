package com.vgo.flashcards.openrouter.deepseek;

import java.util.List;

public record DeepSeekChatResponse(List<DeepSeekChoice> choices) {
    public record DeepSeekChoice(DeepSeekMessage message) {

    }
}
