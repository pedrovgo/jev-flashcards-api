package com.vgo.flashcards.openrouter.jev;

public record JevState(
		String question,
		String correctAnswer,
		String userAnswer
) {
}
