package com.vgo.flashcards.review;

import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatClient;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatRequest;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatResponse;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekMessage;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class CardAnalysisGenerator {

    private final DeepSeekChatClient deepSeekChatClient;
    private final DeepSeekProperties deepSeekProperties;
    private final ObjectMapper objectMapper;

    public CardAnalysisGenerator(
            DeepSeekChatClient deepSeekChatClient,
            DeepSeekProperties deepSeekProperties,
            ObjectMapper objectMapper
    ) {
        this.deepSeekChatClient = deepSeekChatClient;
        this.deepSeekProperties = deepSeekProperties;
        this.objectMapper = objectMapper;
    }

    public CardAnalysisContent generate(String contextJson) {
        final String prompt = deepSeekProperties.analysisInstructions().replace("{context}", contextJson);
        final DeepSeekChatResponse response;
        try {
            response = deepSeekChatClient.chat(new DeepSeekChatRequest(
                    deepSeekProperties.model(),
                    List.of(new DeepSeekMessage("user", prompt))
            ));
        } catch (RestClientException | IllegalStateException exception) {
            throw new CardAnalysisGenerationException("DeepSeek card analysis request failed", exception);
        }

        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices().getFirst().message() == null
                || response.choices().getFirst().message().content() == null) {
            throw new CardAnalysisGenerationException("DeepSeek returned no card analysis content");
        }

        final CardAnalysisContent content;
        try {
            content = objectMapper.readValue(
                    unwrapCodeFence(response.choices().getFirst().message().content()),
                    CardAnalysisContent.class
            );
        } catch (JacksonException exception) {
            throw new CardAnalysisGenerationException("DeepSeek returned invalid card analysis JSON", exception);
        }

        validate(content);
        return content;
    }

    private String unwrapCodeFence(String content) {
        String trimmed = content.trim();
        if (!trimmed.startsWith("```") || !trimmed.endsWith("```")) {
            return trimmed;
        }

        int firstLineBreak = trimmed.indexOf('\n');
        int closingFence = trimmed.lastIndexOf("```");
        if (firstLineBreak < 0 || closingFence <= firstLineBreak) {
            throw new CardAnalysisGenerationException("DeepSeek returned malformed fenced JSON");
        }
        return trimmed.substring(firstLineBreak + 1, closingFence).trim();
    }

    private void validate(CardAnalysisContent content) {
        if (content.referenceAssessment() == null
                || isBlank(content.summary())
                || content.confidence() == null
                || !Double.isFinite(content.confidence())
                || content.confidence() < 0
                || content.confidence() > 1) {
            throw new CardAnalysisGenerationException("DeepSeek card analysis is missing required fields");
        }

        if (content.referenceAssessment() == ReferenceAssessment.UPDATE_RECOMMENDED
                && isBlank(content.proposedAnswer())) {
            throw new CardAnalysisGenerationException("DeepSeek recommended an answer update without a proposal");
        }

        if (content.referenceAssessment() != ReferenceAssessment.UPDATE_RECOMMENDED
                && !isBlank(content.proposedAnswer())) {
            throw new CardAnalysisGenerationException("DeepSeek proposed an answer without recommending an update");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
