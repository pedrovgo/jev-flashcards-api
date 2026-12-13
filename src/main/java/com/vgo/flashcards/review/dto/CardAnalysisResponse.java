package com.vgo.flashcards.review.dto;

import com.vgo.flashcards.review.CardAnalysis;
import com.vgo.flashcards.review.CardAnalysisStatus;
import com.vgo.flashcards.review.ReferenceAssessment;

import java.time.Instant;

public record CardAnalysisResponse(
        Long id,
        Long cardId,
        Long sourceReviewFromId,
        Long sourceReviewThroughId,
        int sourceReviewCount,
        String question,
        String expectedAnswer,
        ReferenceAssessment referenceAssessment,
        String proposedAnswer,
        String summary,
        double confidence,
        String model,
        String promptVersion,
        CardAnalysisStatus status,
        Instant generatedAt,
        Instant decidedAt,
        String acceptedAnswer
) {
    public static CardAnalysisResponse from(CardAnalysis analysis) {
        return new CardAnalysisResponse(
                analysis.getId(),
                analysis.getCard().getId(),
                analysis.getSourceReviewFromId(),
                analysis.getSourceReviewThroughId(),
                analysis.getSourceReviewCount(),
                analysis.getQuestionSnapshot(),
                analysis.getExpectedAnswerSnapshot(),
                analysis.getReferenceAssessment(),
                analysis.getProposedAnswer(),
                analysis.getSummary(),
                analysis.getConfidence(),
                analysis.getModel(),
                analysis.getPromptVersion(),
                analysis.getStatus(),
                analysis.getGeneratedAt(),
                analysis.getDecidedAt(),
                analysis.getAcceptedAnswer()
        );
    }
}
