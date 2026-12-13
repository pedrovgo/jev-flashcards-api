package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import com.vgo.flashcards.card.CardState;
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

    @With
    @Column(nullable = false, length = 4096)
    private String answer;

    @With
    @Column(columnDefinition = "text")
    private String suggestion;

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
