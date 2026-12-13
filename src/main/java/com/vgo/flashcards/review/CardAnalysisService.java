package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardRepository;
import com.vgo.flashcards.config.LearningAnalysisProperties;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekProperties;
import com.vgo.flashcards.review.dto.CardAnalysisResponse;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class CardAnalysisService {
    private static final Logger log = LoggerFactory.getLogger(CardAnalysisService.class);

    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final CardAnalysisRepository analysisRepository;
    private final CardAnalysisGenerator analysisGenerator;
    private final LearningAnalysisProperties properties;
    private final DeepSeekProperties deepSeekProperties;
    private final ObjectMapper objectMapper;

    public CardAnalysisService(
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            CardAnalysisRepository analysisRepository,
            CardAnalysisGenerator analysisGenerator,
            LearningAnalysisProperties properties,
            DeepSeekProperties deepSeekProperties,
            ObjectMapper objectMapper
    ) {
        this.cardRepository = cardRepository;
        this.reviewRepository = reviewRepository;
        this.analysisRepository = analysisRepository;
        this.analysisGenerator = analysisGenerator;
        this.properties = properties;
        this.deepSeekProperties = deepSeekProperties;
        this.objectMapper = objectMapper;
    }

    public CardAnalysisRunResult analyzeEligibleCards() {
        if (!properties.enabled()) {
            return new CardAnalysisRunResult(0, 0);
        }

        int analysesCreated = 0;
        int generationFailures = 0;
        for (Card card : cardRepository.findAllByDeletedFalse()) {
            AnalysisAttempt attempt = analyzeCard(card);
            if (attempt == AnalysisAttempt.CREATED) {
                analysesCreated++;
            } else if (attempt == AnalysisAttempt.FAILED) {
                generationFailures++;
            }
        }
        return new CardAnalysisRunResult(analysesCreated, generationFailures);
    }

    public List<CardAnalysisResponse> findByStatus(CardAnalysisStatus status) {
        return analysisRepository.findByStatusOrderByGeneratedAtAsc(status).stream()
                .map(CardAnalysisResponse::from)
                .toList();
    }

    @Transactional
    public CardAnalysisResponse accept(Long analysisId, String acceptedAnswer) {
        CardAnalysis analysis = getPendingAnalysis(analysisId);
        String finalAnswer = null;
        if (analysis.getReferenceAssessment() == ReferenceAssessment.UPDATE_RECOMMENDED) {
            finalAnswer = acceptedAnswer == null || acceptedAnswer.isBlank()
                    ? analysis.getProposedAnswer()
                    : acceptedAnswer.trim();
            if (finalAnswer == null || finalAnswer.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An accepted answer is required");
            }
            Card card = analysis.getCard();
            card.setAnswer(finalAnswer);
            cardRepository.save(card);
        } else if (acceptedAnswer != null && !acceptedAnswer.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This analysis does not recommend changing the saved answer"
            );
        }

        analysis.accept(finalAnswer);
        return CardAnalysisResponse.from(analysisRepository.save(analysis));
    }

    @Transactional
    public CardAnalysisResponse reject(Long analysisId) {
        CardAnalysis analysis = getPendingAnalysis(analysisId);
        analysis.reject();
        return CardAnalysisResponse.from(analysisRepository.save(analysis));
    }

    private AnalysisAttempt analyzeCard(Card card) {
        long lastAnalyzedReviewId = analysisRepository
                .findTopByCard_IdOrderBySourceReviewThroughIdDesc(card.getId())
                .map(CardAnalysis::getSourceReviewThroughId)
                .orElse(0L);

        List<Review> newReviews = reviewRepository
                .findByCard_IdAndIdGreaterThanAndSnapshotExactTrueOrderByIdAsc(
                        card.getId(),
                        lastAnalyzedReviewId
                );
        if (newReviews.size() < properties.minimumNewReviews()) {
            return AnalysisAttempt.SKIPPED;
        }

        List<Review> recentReviews = reviewRepository
                .findByCard_IdAndSnapshotExactTrueOrderByIdDesc(
                        card.getId(),
                        PageRequest.of(0, properties.recentReviewCount())
                )
                .stream()
                .sorted(Comparator.comparing(Review::getId))
                .toList();
        long lowScoreCount = recentReviews.stream()
                .filter(review -> review.getScore() < properties.lowScoreThreshold())
                .count();
        if (lowScoreCount < properties.minimumLowScores()) {
            return AnalysisAttempt.SKIPPED;
        }

        final CardAnalysisContent content;
        try {
            content = analysisGenerator.generate(toContextJson(card, recentReviews));
        } catch (CardAnalysisGenerationException exception) {
            log.warn("Could not analyze card {}", card.getId(), exception);
            return AnalysisAttempt.FAILED;
        }
        long sourceReviewFromId = recentReviews.getFirst().getId();
        long sourceReviewThroughId = recentReviews.getLast().getId();
        CardAnalysis analysis = CardAnalysis.create(
                cardRepository.getReferenceById(card.getId()),
                sourceReviewFromId,
                sourceReviewThroughId,
                recentReviews.size(),
                card.getQuestion(),
                card.getAnswer(),
                content,
                deepSeekProperties.model(),
                properties.promptVersion()
        );

        try {
            analysisRepository.save(analysis);
            return AnalysisAttempt.CREATED;
        } catch (DataIntegrityViolationException exception) {
            log.info("Analysis already exists for card {} through review {}", card.getId(), sourceReviewThroughId);
            return AnalysisAttempt.SKIPPED;
        }
    }

    private String toContextJson(Card card, List<Review> reviews) {
        AnalysisContext context = new AnalysisContext(
                card.getQuestion(),
                card.getAnswer(),
                reviews.stream().map(ReviewEvidence::from).toList()
        );
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JacksonException exception) {
            throw new CardAnalysisGenerationException("Could not serialize review analysis context", exception);
        }
    }

    private CardAnalysis getPendingAnalysis(Long analysisId) {
        CardAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found"));
        if (analysis.getStatus() != CardAnalysisStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Analysis has already been decided");
        }
        return analysis;
    }

    private record AnalysisContext(
            String currentQuestion,
            String currentExpectedAnswer,
            List<ReviewEvidence> reviews
    ) {
    }

    private record ReviewEvidence(
            Long reviewId,
            Instant reviewedAt,
            String questionSnapshot,
            String expectedAnswerSnapshot,
            String userAnswer,
            double score,
            String rating,
            String priorFeedback
    ) {
        static ReviewEvidence from(Review review) {
            return new ReviewEvidence(
                    review.getId(),
                    review.getReviewedAt(),
                    review.getQuestionSnapshot(),
                    review.getExpectedAnswerSnapshot(),
                    review.getAnswer(),
                    review.getScore(),
                    review.getRating().name(),
                    review.getSuggestion()
            );
        }
    }

    private enum AnalysisAttempt {
        CREATED,
        SKIPPED,
        FAILED
    }
}
