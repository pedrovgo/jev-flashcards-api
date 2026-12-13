package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardRepository;
import com.vgo.flashcards.config.LearningAnalysisProperties;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import com.vgo.flashcards.review.dto.CardAnalysisResponse;
import io.github.openspacedrepetition.Rating;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardAnalysisServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private CardAnalysisRepository analysisRepository;

    @Mock
    private CardAnalysisGenerator analysisGenerator;

    private CardAnalysisService cardAnalysisService;

    @BeforeEach
    void setUp() {
        cardAnalysisService = new CardAnalysisService(
                cardRepository,
                reviewRepository,
                analysisRepository,
                analysisGenerator,
                new LearningAnalysisProperties(true, 3, 5, 80, 2, "v1"),
                new DeepSeekProperties("deepseek/model", "review", "define", "analysis"),
                new ObjectMapper()
        );
    }

    @Test
    void createsAnalysisWhenTheConfiguredReviewThresholdsAreMet() {
        Card card = card();
        when(cardRepository.findAllByDeletedFalse()).thenReturn(List.of(card));
        when(analysisRepository.findTopByCard_IdOrderBySourceReviewThroughIdDesc(card.getId()))
                .thenReturn(Optional.empty());
        when(reviewRepository.findByCard_IdAndIdGreaterThanAndSnapshotExactTrueOrderByIdAsc(card.getId(), 0L))
                .thenReturn(List.of(review(3L, 70), review(4L, 75), review(5L, 90)));
        when(reviewRepository.findByCard_IdAndSnapshotExactTrueOrderByIdDesc(
                org.mockito.ArgumentMatchers.eq(card.getId()),
                any(Pageable.class)
        )).thenReturn(List.of(
                review(5L, 90),
                review(4L, 75),
                review(3L, 70),
                review(2L, 80),
                review(1L, 60)
        ));
        when(analysisGenerator.generate(anyString())).thenReturn(content());
        when(cardRepository.getReferenceById(card.getId())).thenReturn(card);

        CardAnalysisRunResult result = cardAnalysisService.analyzeEligibleCards();

        assertEquals(1, result.analysesCreated());
        assertEquals(0, result.generationFailures());
        ArgumentCaptor<CardAnalysis> analysisCaptor = ArgumentCaptor.forClass(CardAnalysis.class);
        verify(analysisRepository).save(analysisCaptor.capture());
        assertEquals(1L, analysisCaptor.getValue().getSourceReviewFromId());
        assertEquals(5L, analysisCaptor.getValue().getSourceReviewThroughId());
        assertEquals(5, analysisCaptor.getValue().getSourceReviewCount());
    }

    @Test
    void skipsAnalysisWhenThereAreNotEnoughNewReviews() {
        Card card = card();
        when(cardRepository.findAllByDeletedFalse()).thenReturn(List.of(card));
        when(analysisRepository.findTopByCard_IdOrderBySourceReviewThroughIdDesc(card.getId()))
                .thenReturn(Optional.empty());
        when(reviewRepository.findByCard_IdAndIdGreaterThanAndSnapshotExactTrueOrderByIdAsc(card.getId(), 0L))
                .thenReturn(List.of(review(1L, 50), review(2L, 60)));

        CardAnalysisRunResult result = cardAnalysisService.analyzeEligibleCards();

        assertEquals(0, result.analysesCreated());
        assertEquals(0, result.generationFailures());
        verify(analysisGenerator, never()).generate(anyString());
    }

    @Test
    void acceptsAnAnswerProposalAndRecordsTheDecision() {
        Card card = card();
        CardAnalysis analysis = CardAnalysis.create(
                card,
                1L,
                5L,
                5,
                card.getQuestion(),
                card.getAnswer(),
                new CardAnalysisContent(
                        ReferenceAssessment.UPDATE_RECOMMENDED,
                        "Revised expected answer",
                        "Clear summary. Dica de fixação: revise o ponto principal.",
                        0.91
                ),
                "deepseek/model",
                "v1"
        );
        analysis.setId(7L);
        when(analysisRepository.findById(7L)).thenReturn(Optional.of(analysis));
        when(analysisRepository.save(analysis)).thenReturn(analysis);

        CardAnalysisResponse response = cardAnalysisService.accept(7L, "Edited accepted answer");

        assertEquals("Edited accepted answer", card.getAnswer());
        assertEquals(CardAnalysisStatus.ACCEPTED, response.status());
        assertEquals("Edited accepted answer", response.acceptedAnswer());
        verify(cardRepository).save(card);
    }

    private Card card() {
        Card card = new Card();
        card.setId(11L);
        card.setQuestion("Question");
        card.setAnswer("Expected answer");
        return card;
    }

    private Review review(Long id, double score) {
        Review review = new Review();
        review.setId(id);
        review.setQuestionSnapshot("Question");
        review.setExpectedAnswerSnapshot("Expected answer");
        review.setAnswer("User answer " + id);
        review.setScore(score);
        review.setRating(Rating.GOOD);
        review.setSuggestion(null);
        review.setSnapshotExact(true);
        return review;
    }

    private CardAnalysisContent content() {
        return new CardAnalysisContent(
                ReferenceAssessment.ADEQUATE,
                null,
                "A concise summary. Dica de fixação: revise o conceito.",
                0.9
        );
    }
}
