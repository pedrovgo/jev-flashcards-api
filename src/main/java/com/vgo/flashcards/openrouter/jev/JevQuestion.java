package com.vgo.flashcards.openrouter.jev;

import java.util.List;

public record JevQuestion(
		String type,
		String instructions,
		List<String> criteria
) {
}
