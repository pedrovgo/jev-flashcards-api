package com.vgo.flashcards.card.suggestion;

import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatRequest;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekMessage;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeepSeekChatSuggestionRequestFactory {

    private final String model;
    private final String instructions;

    public DeepSeekChatSuggestionRequestFactory(DeepSeekProperties deepSeekProperties) {
        this.model = deepSeekProperties.model();
        this.instructions = deepSeekProperties.instructions();
    }

    public DeepSeekChatRequest createRequest(String question, String expectedAnswer, String givenAnswer, double achievedScore) {
        return new DeepSeekChatRequest(
                model,
                List.of(buildMessage(question, expectedAnswer, givenAnswer, achievedScore))
        );
    }

    private DeepSeekMessage buildMessage(String question, String expectedAnswer, String givenAnswer, double achievedScore) {
        String messageContent = String.format(
                instructions,
                question,
                expectedAnswer,
                givenAnswer,
                achievedScore
        );
        return new DeepSeekMessage("user", messageContent);
    }
}
