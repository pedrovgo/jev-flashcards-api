package com.vgo.flashcards.card;

import com.vgo.flashcards.card.dto.CardRequest;
import com.vgo.flashcards.card.dto.CardResponse;
import com.vgo.flashcards.card.chat.AnswerSuggestionService;
import com.vgo.flashcards.review.ReviewService;
import com.vgo.flashcards.review.dto.ReviewRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cards")
public class CardController {
    private final CardService cardService;
    private final ReviewService reviewService;
    private final AnswerSuggestionService answerSuggestionService;

    public CardController(
            CardService cardService,
            ReviewService reviewService,
            AnswerSuggestionService answerSuggestionService
    ) {
        this.cardService = cardService;
        this.reviewService = reviewService;
        this.answerSuggestionService = answerSuggestionService;
    }

    @GetMapping(path = "/next")
    public CardResponse getNextCard(@RequestParam Long deckId) {
        return cardService.getNextCard(deckId);
    }

    @PostMapping
    public CardResponse createCard(@RequestBody CardRequest request) {
        return cardService.createCard(request);
    }

    @PostMapping(path = "/suggest")
    public CardResponse suggestAnswer(@RequestBody CardRequest request) {
        final String suggestion = answerSuggestionService.suggestDraftAnswer(
                request.getQuestion(),
                request.getAnswer()
        );
        return CardResponse.builder().suggestion(suggestion).build();
    }

    @PostMapping(path = "/{id}/review")
    public CardResponse reviewFlashcard(@PathVariable Long id, @RequestBody ReviewRequest request) {
        return reviewService.reviewFlashcard(id, request.getAnswer());
    }

    @DeleteMapping(path = "/{id}")
    public void deleteCard(@PathVariable Long id) {
        cardService.deleteCard(id);
    }
}
