package com.vgo.flashcards.review;

public class CardAnalysisGenerationException extends RuntimeException {
    public CardAnalysisGenerationException(String message) {
        super(message);
    }

    public CardAnalysisGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
