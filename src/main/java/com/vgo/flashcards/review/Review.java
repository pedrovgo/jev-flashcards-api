package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardState;
import io.github.openspacedrepetition.Rating;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.With;

import java.time.Instant;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    private Instant reviewedAt;

    @Column(nullable = false, length = 512)
    private String questionSnapshot;

    @Column(nullable = false, length = 4096)
    private String expectedAnswerSnapshot;

    @With
    @Column(nullable = false, length = 4096)
    private String answer;

    @With
    @Column(columnDefinition = "text")
    private String suggestion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Rating rating;

    @Column(nullable = false)
    private boolean snapshotExact;

    private Double score;

    @Enumerated(EnumType.STRING)
    private CardState state;

    private Double stability;

    private Double difficulty;

    public Review updateFromCard(Card card, Rating rating) {
        this.card = card;
        this.questionSnapshot = card.getQuestion();
        this.expectedAnswerSnapshot = card.getAnswer();
        this.state = card.getState();
        this.score = card.getScore();
        this.rating = rating;
        this.stability = card.getStability();
        this.difficulty = card.getDifficulty();
        this.reviewedAt = card.getLastReview();
        this.snapshotExact = true;
        return this;
    }
}
