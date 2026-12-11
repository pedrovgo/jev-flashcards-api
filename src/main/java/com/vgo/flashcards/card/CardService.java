package com.vgo.flashcards.card;

import com.vgo.flashcards.card.dto.CardRequest;
import com.vgo.flashcards.card.dto.CardResponse;
import com.vgo.flashcards.review.ReviewService;
import com.vgo.flashcards.review.dto.ReviewRequest;
import com.vgo.flashcards.card.chat.DeepSeekChatSuggestionRequestFactory;
import com.vgo.flashcards.deck.Deck;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatClient;
import com.vgo.flashcards.openrouter.deepseek.DeepSeekChatResponse;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class CardService {

    final CardRepository cardRepository;
    final ReviewService reviewService;
    final DeepSeekChatClient deepSeekChatClient;
    final DeepSeekChatSuggestionRequestFactory deepSeekChatSuggestionRequestFactory;

    public CardService(
            CardRepository  cardRepository,
            ReviewService reviewService,
            DeepSeekChatClient deepSeekChatClient,
            DeepSeekChatSuggestionRequestFactory deepSeekChatSuggestionRequestFactory
    ) {
        this.cardRepository = cardRepository;
        this.reviewService = reviewService;
        this.deepSeekChatClient = deepSeekChatClient;
        this.deepSeekChatSuggestionRequestFactory = deepSeekChatSuggestionRequestFactory;
    }

    public CardResponse getNextCard(Long deckId) {
        final Card card = cardRepository.findFirstByDeckIdAndDeletedFalseOrderByDueAsc(deckId);
        return card.toResponse();
    }

    public CardResponse createCard(CardRequest cardRequest) {
        final Card card = new Card();
        card.setDeck(Deck.builder().id(cardRequest.getDeckId()).build());
        card.setQuestion(cardRequest.getQuestion());
        card.setAnswer(cardRequest.getAnswer());
        card.setDeleted(false);

        return resetAndSaveCard(card).toResponse();
    }

    public CardResponse suggestAnswer(CardRequest cardRequest) {
        final String suggestedAnswer = generateAnswerSuggestion(cardRequest);
        return CardResponse.builder().suggestion(suggestedAnswer).build();
    }

    private Card resetAndSaveCard(Card card) {
        card.setFsrsId(null);
        card.setScore(null);
        card.updateFromFsrsCard(card.toFsrsCard());
        cardRepository.save(card);
        return card;
    }

    @Transactional
    public CardResponse reviewFlashcard(ReviewRequest reviewRequest) {
        Card card = cardRepository.findById(reviewRequest.getCardId()).orElseThrow();
        Card reviewedCard = reviewService.reviewFlashcard(card, reviewRequest.getAnswer());
        cardRepository.save(reviewedCard);

        CardResponse response = reviewedCard.toResponse();

        if (!reviewService.isEasy(reviewedCard.getScore())) {
            response = response.withSuggestion(generateAnswerReview(reviewRequest, reviewedCard));
        }

        return response;
    }

    private String generateAnswerReview(ReviewRequest reviewRequest, Card card) {
        final DeepSeekChatResponse response = deepSeekChatClient.chat(
                deepSeekChatSuggestionRequestFactory.createReviewAnswerRequest(
                        card.getQuestion(), card.getAnswer(), reviewRequest.getAnswer(), card.getScore()
                )
        );
        return response.choices().getFirst().message().content();
    }

    private String generateAnswerSuggestion(CardRequest cardRequest) {
        final DeepSeekChatResponse response = deepSeekChatClient.chat(
                deepSeekChatSuggestionRequestFactory.createDefineAnswerRequest(
                        cardRequest.getQuestion(), cardRequest.getAnswer()
                )
        );
        return response.choices().getFirst().message().content();
    }

    @Transactional
    public void resetCards(Long deckId) {
        cardRepository.findAllByDeckIdAndDeletedFalse(deckId).forEach(this::resetAndSaveCard);
    }

    @Transactional
    public void deleteCard(Long cardId) {
        cardRepository.softDeleteById(cardId);
    }
}
