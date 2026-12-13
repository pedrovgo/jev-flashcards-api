package com.vgo.flashcards.openrouter.deepseek;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("openrouter.deepseek")
public record DeepSeekProperties(
        String model,
        String reviewInstructions,
        String defineInstructions,
        String analysisInstructions
) {
}
