package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardRepository;
import io.github.openspacedrepetition.Rating;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class ReviewHistoryService {

    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;

    public ReviewHistoryService(CardRepository cardRepository, ReviewRepository reviewRepository) {
        this.cardRepository = cardRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public void recordReview(Card card, String answer, Rating rating, String suggestion) {
        final Card savedCard = cardRepository.save(card);
        final Review review = new Review()
                .updateFromCard(savedCard, rating)
                .withAnswer(answer)
                .withSuggestion(suggestion);
        reviewRepository.save(review);
    }
}
