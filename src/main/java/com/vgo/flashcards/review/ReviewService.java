package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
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

    private final ReviewRepository reviewRepository;
    private final JevDecisionClient jevDecisionClient;
    private final JevDecisionReviewRequestFactory jevDecisionReviewRequestFactory;
    private final Scheduler scheduler;

    public ReviewService(
            ReviewRepository reviewRepository,
            JevDecisionClient jevDecisionClient,
            JevDecisionReviewRequestFactory jevDecisionReviewRequestFactory,
            Scheduler scheduler
    ) {
        this.reviewRepository = reviewRepository;
        this.jevDecisionClient = jevDecisionClient;
        this.jevDecisionReviewRequestFactory = jevDecisionReviewRequestFactory;
        this.scheduler = scheduler;
    }

    public Card reviewFlashcard(Card card, String userAnswer) {
        final io.github.openspacedrepetition.Card fsrsCard = card.toFsrsCard();
        final Pair<Rating,Double> ratingScorePair = this.classifyReview(card, userAnswer);
        final CardAndReviewLog cardReview = scheduler.reviewCard(fsrsCard, ratingScorePair.getFirst());

        card.setScore(ratingScorePair.getSecond());

        final Card updatedCard = card.updateFromFsrsCard(cardReview.card());
        final Review review = new Review().updateFromCard(updatedCard).withAnswer(userAnswer);
        reviewRepository.save(review);
        return updatedCard;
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

    public boolean isEasy(Double score) {
        return mapScoreToRating(score).equals(Rating.EASY);
    }
}
