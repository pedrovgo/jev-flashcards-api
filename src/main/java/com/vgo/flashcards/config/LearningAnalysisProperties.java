package com.vgo.flashcards.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("learning.analysis")
public record LearningAnalysisProperties(
        boolean enabled,
        int minimumNewReviews,
        int recentReviewCount,
        double lowScoreThreshold,
        int minimumLowScores,
        String promptVersion
) {
    public LearningAnalysisProperties {
        if (minimumNewReviews < 1
                || recentReviewCount < minimumNewReviews
                || minimumLowScores < 1
                || minimumLowScores > recentReviewCount) {
            throw new IllegalArgumentException("Invalid learning analysis review thresholds");
        }
    }
}
