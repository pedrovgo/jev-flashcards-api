package com.vgo.flashcards.openrouter.jev;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("openrouter.jev")
public record JevProperties(
		String model,
		String instructions,
		List<String> criteria
) {
}
