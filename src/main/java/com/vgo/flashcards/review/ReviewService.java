package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardRepository;
import com.vgo.flashcards.card.chat.AnswerSuggestionService;
import com.vgo.flashcards.card.dto.CardResponse;
import com.vgo.flashcards.openrouter.jev.JevDecisionClient;
import com.vgo.flashcards.openrouter.jev.JevDecisionRequest;
import com.vgo.flashcards.openrouter.jev.JevDecisionResponse;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;

@Service
public class ReviewService {

    private final CardRepository cardRepository;
    private final ReviewHistoryService reviewHistoryService;
    private final JevDecisionClient jevDecisionClient;
    private final JevDecisionReviewRequestFactory jevDecisionReviewRequestFactory;
    private final Scheduler scheduler;
    private final AnswerSuggestionService answerSuggestionService;

    public ReviewService(
            CardRepository cardRepository,
            ReviewHistoryService reviewHistoryService,
            JevDecisionClient jevDecisionClient,
            JevDecisionReviewRequestFactory jevDecisionReviewRequestFactory,
            Scheduler scheduler,
            AnswerSuggestionService answerSuggestionService
    ) {
        this.cardRepository = cardRepository;
        this.reviewHistoryService = reviewHistoryService;
        this.jevDecisionClient = jevDecisionClient;
        this.jevDecisionReviewRequestFactory = jevDecisionReviewRequestFactory;
        this.scheduler = scheduler;
        this.answerSuggestionService = answerSuggestionService;
    }

    public CardResponse reviewFlashcard(Long cardId, String userAnswer) {
        final Card card = cardRepository.findById(cardId).orElseThrow();
        final ReviewOutcome reviewOutcome = applyReview(card, userAnswer);
        final Card reviewedCard = reviewOutcome.card();
        final String suggestion = isEasy(reviewedCard.getScore()) ? null
                : answerSuggestionService.suggestReviewAnswer(
                        reviewedCard.getQuestion(),
                        reviewedCard.getAnswer(),
                        userAnswer,
                        reviewedCard.getScore()
                );

        reviewHistoryService.recordReview(reviewedCard, userAnswer, reviewOutcome.rating(), suggestion);

        final CardResponse response = reviewedCard.toResponse();
        return suggestion == null ? response : response.withSuggestion(suggestion);
    }

    private ReviewOutcome applyReview(Card card, String userAnswer) {
        final io.github.openspacedrepetition.Card fsrsCard = card.toFsrsCard();
        final Pair<Rating,Double> ratingScorePair = this.classifyReview(card, userAnswer);
        final CardAndReviewLog cardReview = scheduler.reviewCard(fsrsCard, ratingScorePair.getFirst());

        card.setScore(ratingScorePair.getSecond());

        return new ReviewOutcome(card.updateFromFsrsCard(cardReview.card()), ratingScorePair.getFirst());
    }

    private Pair<Rating, Double> classifyReview(Card card, String userAnswer) {
        JevDecisionRequest request = this.jevDecisionReviewRequestFactory.createRequest(card, userAnswer);
        JevDecisionResponse response = jevDecisionClient.classify(request);
        JevDecisionResponse.JevAnswer assessment = response.answers().get("assessment");

        final int legendCount = assessment.legend().size() - 1;
        final Double result = (assessment.score() * 100) / legendCount;

        return Pair.of(mapScoreToRating(result), result);
    }

    private Rating mapScoreToRating(Double score) {
        if (score >= 90) {
            return Rating.EASY;
        } else if (score >= 80) {
            return Rating.GOOD;
        } else if (score >= 70) {
            return Rating.HARD;
        }
        return Rating.AGAIN;
    }

    private boolean isEasy(Double score) {
        return mapScoreToRating(score).equals(Rating.EASY);
    }

    private record ReviewOutcome(Card card, Rating rating) {
    }
}
