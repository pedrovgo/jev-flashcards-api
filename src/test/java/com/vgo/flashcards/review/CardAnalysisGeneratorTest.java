package com.vgo.flashcards.review;

import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatClient;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatResponse;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekMessage;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardAnalysisGeneratorTest {

    @Mock
    private DeepSeekChatClient deepSeekChatClient;

    private CardAnalysisGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new CardAnalysisGenerator(
                deepSeekChatClient,
                new DeepSeekProperties("deepseek/model", "review", "define", "Analyze {context}"),
                new ObjectMapper()
        );
    }

    @Test
    void parsesStructuredAnalysisFromFencedJson() {
        String content = """
                ```json
                {
                  "referenceAssessment": "UPDATE_RECOMMENDED",
                  "proposedAnswer": "The improved answer",
                  "summary": "A concise summary. Dica de fixação: revise o conceito principal.",
                  "confidence": 0.9
                }
                ```
                """;
        when(deepSeekChatClient.chat(any())).thenReturn(response(content));

        CardAnalysisContent result = generator.generate("{\"review\":\"evidence\"}");

        assertEquals(ReferenceAssessment.UPDATE_RECOMMENDED, result.referenceAssessment());
        assertEquals("The improved answer", result.proposedAnswer());
    }

    @Test
    void rejectsAnswerProposalUnlessTheReferenceNeedsUpdating() {
        String content = """
                {
                  "referenceAssessment": "ADEQUATE",
                  "proposedAnswer": "Unexpected change",
                  "summary": "Summary. Dica de fixação: relembre o conceito.",
                  "confidence": 0.9
                }
                """;
        when(deepSeekChatClient.chat(any())).thenReturn(response(content));

        org.junit.jupiter.api.Assertions.assertThrows(
                CardAnalysisGenerationException.class,
                () -> generator.generate("{\"review\":\"evidence\"}")
        );
    }

    private DeepSeekChatResponse response(String content) {
        return new DeepSeekChatResponse(List.of(
                new DeepSeekChatResponse.DeepSeekChoice(new DeepSeekMessage("assistant", content))
        ));
    }
}
