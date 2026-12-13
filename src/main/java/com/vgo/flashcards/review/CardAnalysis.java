package com.vgo.flashcards.review;

import com.vgo.flashcards.card.Card;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Data
@NoArgsConstructor
public class CardAnalysis {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    @Column(nullable = false)
    private Long sourceReviewFromId;

    @Column(nullable = false)
    private Long sourceReviewThroughId;

    @Column(nullable = false)
    private Integer sourceReviewCount;

    @Column(nullable = false, length = 512)
    private String questionSnapshot;

    @Column(nullable = false, columnDefinition = "text")
    private String expectedAnswerSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReferenceAssessment referenceAssessment;

    @Column(columnDefinition = "text")
    private String proposedAnswer;

    @Column(nullable = false, columnDefinition = "text")
    private String summary;

    @Column(nullable = false)
    private Double confidence;

    @Column(nullable = false, length = 128)
    private String model;

    @Column(nullable = false, length = 100)
    private String promptVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CardAnalysisStatus status = CardAnalysisStatus.PENDING;

    @Column(nullable = false)
    private Instant generatedAt;

    private Instant decidedAt;

    @Column(columnDefinition = "text")
    private String acceptedAnswer;

    public static CardAnalysis create(
            Card card,
            Long sourceReviewFromId,
            Long sourceReviewThroughId,
            int sourceReviewCount,
            String questionSnapshot,
            String expectedAnswerSnapshot,
            CardAnalysisContent content,
            String model,
            String promptVersion
    ) {
        CardAnalysis analysis = new CardAnalysis();
        analysis.card = card;
        analysis.sourceReviewFromId = sourceReviewFromId;
        analysis.sourceReviewThroughId = sourceReviewThroughId;
        analysis.sourceReviewCount = sourceReviewCount;
        analysis.questionSnapshot = questionSnapshot;
        analysis.expectedAnswerSnapshot = expectedAnswerSnapshot;
        analysis.referenceAssessment = content.referenceAssessment();
        analysis.proposedAnswer = content.proposedAnswer();
        analysis.summary = content.summary();
        analysis.confidence = content.confidence();
        analysis.model = model;
        analysis.promptVersion = promptVersion;
        analysis.generatedAt = Instant.now();
        return analysis;
    }

    public void accept(String answer) {
        this.status = CardAnalysisStatus.ACCEPTED;
        this.decidedAt = Instant.now();
        this.acceptedAnswer = answer;
    }

    public void reject() {
        this.status = CardAnalysisStatus.REJECTED;
        this.decidedAt = Instant.now();
    }
}
