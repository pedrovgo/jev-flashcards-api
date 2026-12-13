package com.vgo.flashcards.card.chat;

import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatClient;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatRequest;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatResponse;
import org.springframework.stereotype.Service;

@Service
public class AnswerSuggestionService {

    private final DeepSeekChatClient deepSeekChatClient;
    private final DeepSeekChatSuggestionRequestFactory requestFactory;

    public AnswerSuggestionService(
            DeepSeekChatClient deepSeekChatClient,
            DeepSeekChatSuggestionRequestFactory requestFactory
    ) {
        this.deepSeekChatClient = deepSeekChatClient;
        this.requestFactory = requestFactory;
    }

    public String suggestDraftAnswer(String question, String givenAnswer) {
        return requestSuggestion(requestFactory.createDefineAnswerRequest(question, givenAnswer));
    }

    public String suggestReviewAnswer(
            String question,
            String expectedAnswer,
            String givenAnswer,
            double achievedScore
    ) {
        return requestSuggestion(
                requestFactory.createReviewAnswerRequest(question, expectedAnswer, givenAnswer, achievedScore)
        );
    }

    private String requestSuggestion(DeepSeekChatRequest request) {
        final DeepSeekChatResponse response = deepSeekChatClient.chat(request);
        return response.choices().getFirst().message().content();
    }
}
