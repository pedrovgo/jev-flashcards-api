package com.vgo.flashcards.card.chat;

import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatRequest;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekMessage;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeepSeekChatSuggestionRequestFactory {

    private final String model;
    private final String reviewInstructions;
    private final String defineInstructions;

    public DeepSeekChatSuggestionRequestFactory(DeepSeekProperties deepSeekProperties) {
        this.model = deepSeekProperties.model();
        this.reviewInstructions = deepSeekProperties.reviewInstructions();
        this.defineInstructions = deepSeekProperties.defineInstructions();
    }

    public DeepSeekChatRequest createReviewAnswerRequest(String question, String expectedAnswer, String givenAnswer, double achievedScore) {
        return new DeepSeekChatRequest(
                model,
                List.of(buildMessage(reviewInstructions, question, expectedAnswer, givenAnswer, achievedScore))
        );
    }

    public DeepSeekChatRequest createDefineAnswerRequest(String question, String givenAnswer) {
        return new DeepSeekChatRequest(
                model,
                List.of(buildMessage(defineInstructions, question, givenAnswer))
        );
    }

    private DeepSeekMessage buildMessage(String instructions, Object... args) {
        String messageContent = String.format(instructions, args);
        return new DeepSeekMessage("user", messageContent);
    }
}
