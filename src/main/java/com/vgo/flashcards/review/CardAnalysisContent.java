package com.vgo.flashcards.review;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CardAnalysisContent(
        ReferenceAssessment referenceAssessment,
        String proposedAnswer,
        String summary,
        Double confidence
) {
}
