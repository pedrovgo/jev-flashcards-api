package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardState;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Data
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    private Instant reviewedAt;

    private Double score;

    @Enumerated(EnumType.STRING)
    private CardState state;

    private Double stability;

    private Double difficulty;

    public Review updateFromCard(Card card) {
        this.card = card;
        this.state = card.getState();
        this.score = card.getScore();
        this.stability = card.getStability();
        this.difficulty = card.getDifficulty();
        this.reviewedAt = card.getLastReview();
        return this;
    }
}
