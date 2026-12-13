# Flashcards API

A REST API for creating decks and flashcards, and reviewing answers with spaced repetition (FSRS). During a review, the model configured in OpenRouter compares the user's answer with the saved answer by meaning, considering key concepts and factual correctness rather than exact wording. The rubric gives full credit when all essential concepts are reasonably covered, regardless of sentence order, and does not penalize paraphrases or omissions that do not change the meaning. The resulting score determines the rating used by FSRS. DeepSeek can suggest improvements to a draft answer, provide feedback on review scores below 90, and analyze recurring mistakes on demand.

## Technologies

- Java 21 and Spring Boot
- PostgreSQL 16
- Spring Data JPA and Flyway
- FSRS
- OpenRouter (required for reviews, suggestions, and study analyses)

## Requirements

- JDK 21
- Docker and Docker Compose
- An OpenRouter API key to review cards, generate answer suggestions, and run study analyses

## Configuration

Create a `.env` file in the project root. It is ignored by Git:

```dotenv
POSTGRES_USER=flashcards
POSTGRES_PASSWORD=change-this-password
POSTGRES_DB=flashcards
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
OPENROUTER_API_KEY=your-openrouter-api-key
```

`POSTGRES_HOST` and `POSTGRES_PORT` are used by the application; their default values are `localhost` and `5432`. `OPENROUTER_API_KEY` can be left empty to start the application and use endpoints that do not call AI. Reviews, answer suggestions, and study analyses require a valid key.

The Jev evaluation model and DeepSeek model and prompts are configured under `openrouter.jev` and `openrouter.deepseek` in `src/main/resources/application.yaml`. The study-analysis prompt defaults to Brazilian Portuguese, including the generated text; change `openrouter.deepseek.analysis-instructions` there to use another language. DeepSeek suggests improvements to draft answers, provides feedback on review scores below 90, and creates analyses from card and review history when triggered manually. This first version does not use RAG or external source documents.

Learning analysis is configured under `learning.analysis`. By default, a card is analyzed after at least two new reviews with exact context snapshots, when at least two of its latest five reviews scored below 90. The thresholds are configurable. The **Study Insights** screen triggers the eligibility check manually. Existing reviews are backfilled with the card's current question and answer but marked as approximate, so they are excluded from analysis.

Each analysis contains a reference assessment, a concise `summary`, an optional proposed answer, and a confidence score. The summary consolidates the relevant difficulty, the correct concept and the practical fixation guidance, ending with `Dica de fixação:`. The saved card answer is changed only after manual approval.

## Run

Start PostgreSQL:

```bash
docker compose up -d postgres
```

Start the API in another terminal:

```bash
./mvnw spring-boot:run
```

The application is available at `http://localhost:8080`. Flyway applies database migrations automatically at startup.

To use the web interface, start the API and open `view/index.html` in a browser. Use **Add Deck** to open the deck-creation modal. Each deck row has **Add Card**, **Review**, and **Delete** controls. **Add Card** opens a form for the selected deck. After entering a question and draft answer, click **Suggest Answer** to request DeepSeek feedback; it appears in a read-only suggestion field. **Review** loads the next card and opens a form for the answer. After submission, a result dialog displays the score and saved answer, and includes DeepSeek feedback when the score is below 90. Closing the result dialog loads the next card in that deck. **Study Insights** lists pending analyses with a concise summary containing the relevant difficulty, the correct concept and a final fixation tip. When appropriate, you can edit and accept a proposed answer update or reject the analysis; card answers are never changed automatically. Use **Run analysis now** to trigger the eligibility check.

To run the tests:

```bash
./mvnw test
```

## Endpoints

All endpoints accept and return JSON.

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/decks` | Lists decks that have not been deleted |
| `POST` | `/api/v1/decks` | Creates a deck |
| `POST` | `/api/v1/decks/{deckId}/reset` | Resets the review state of active cards in a deck |
| `DELETE` | `/api/v1/decks/{deckId}` | Soft-deletes a deck |
| `GET` | `/api/v1/cards/next?deckId={deckId}` | Gets the next non-deleted card in a deck, ordered by due date |
| `POST` | `/api/v1/cards` | Creates a card in a deck |
| `POST` | `/api/v1/cards/suggest` | Gets DeepSeek feedback on a draft answer |
| `POST` | `/api/v1/cards/{id}/review` | Reviews a card's answer |
| `DELETE` | `/api/v1/cards/{id}` | Soft-deletes a card |
| `GET` | `/api/v1/reviews/analyses?status=PENDING` | Lists card analyses by status |
| `POST` | `/api/v1/reviews/analyses/run` | Runs the eligibility check and creates analyses |
| `POST` | `/api/v1/reviews/analyses/{analysisId}/accept` | Accepts a study insight and optional answer update |
| `POST` | `/api/v1/reviews/analyses/{analysisId}/reject` | Rejects a study insight |

### List decks

```bash
curl http://localhost:8080/api/v1/decks
```

### Create a deck

```bash
curl -X POST http://localhost:8080/api/v1/decks \
  -H 'Content-Type: application/json' \
  -d '{"title":"Biology"}'
```

Response:

```json
{
  "id": 1,
  "title": "Biology"
}
```

### Create a card

Use the ID of the created deck as `deckId`.

```bash
curl -X POST http://localhost:8080/api/v1/cards \
  -H 'Content-Type: application/json' \
  -d '{
    "deckId": 1,
    "question": "What is the basic unit of life?",
    "answer": "The cell."
  }'
```

### Get the next card in a deck

```bash
curl 'http://localhost:8080/api/v1/cards/next?deckId=1'
```

### Get feedback on a draft answer

Send the question and draft answer to receive a suggested improvement in the response's `suggestion` field.

```bash
curl -X POST http://localhost:8080/api/v1/cards/suggest \
  -H 'Content-Type: application/json' \
  -d '{
    "question": "What is the basic unit of life?",
    "answer": "The smallest unit that can perform life processes."
  }'
```

### Review a card

Send the user's answer. The card `id` is specified in the URL path.

```bash
curl -X POST http://localhost:8080/api/v1/cards/1/review \
  -H 'Content-Type: application/json' \
  -d '{"answer":"The cell"}'
```

The response includes the card data and the semantic review score (`score`). For scores below 90, it also includes a `suggestion` generated by DeepSeek. Each successful review is stored with the user's answer, the question and expected-answer snapshots used for grading, timestamp, score, FSRS rating and state, stability, difficulty, and any generated suggestion. Exact snapshots make later analysis reliable even if a card is edited. In the browser interface, the review result is shown in a dialog with the score, the card's saved answer, and the suggestion when present.

### Review and decide on study insights

List pending analyses:

```bash
curl 'http://localhost:8080/api/v1/reviews/analyses?status=PENDING'
```

Run the eligibility check manually:

```bash
curl -X POST http://localhost:8080/api/v1/reviews/analyses/run
```

Accept an answer proposal, optionally editing it first:

```bash
curl -X POST http://localhost:8080/api/v1/reviews/analyses/1/accept \
  -H 'Content-Type: application/json' \
  -d '{"acceptedAnswer":"The revised answer to save on the card."}'
```

If the analysis does not recommend changing the saved answer, omit `acceptedAnswer` to mark the insight as reviewed without changing the card.

Reject an analysis:

```bash
curl -X POST http://localhost:8080/api/v1/reviews/analyses/1/reject
```

### Delete a card

Card deletion is soft: the card remains in the database but is excluded from the next-card lookup.

```bash
curl -X DELETE http://localhost:8080/api/v1/cards/1
```

### Delete a deck

Deck deletion is soft: the deck is hidden from `GET /api/v1/decks` but remains in the database.

```bash
curl -X DELETE http://localhost:8080/api/v1/decks/1
```

### Reset a deck

Resetting a deck returns all non-deleted cards to their initial FSRS review state and clears their previous review scores. Card questions and answers are preserved.

```bash
curl -X POST http://localhost:8080/api/v1/decks/1/reset
```

Deck titles do not need to be unique.

## Project structure

```text
src/main/java/com/vgo/flashcards/
├── card/       # Card API and operations
│   └── chat/   # DeepSeek answer suggestions
├── deck/       # Decks
├── review/     # Review workflow, history, and generated study analyses
├── config/     # FSRS and learning-analysis configuration
└── openrouter/ # Jev and DeepSeek integrations
src/main/resources/
└── db/migration/ # Flyway migrations
view/              # Browser-based interface
```
