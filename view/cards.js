const CARDS_MODAL_VALUES = {
    title: 'Add Card',
    submitButtonText: 'Submit',
    additionalActions: [
        {
            label: 'Suggest Answer',
            name: 'suggestion',
            action: async (form) => {
                if (!form.checkValidity()) {
                    alert('Please fill out all required fields before suggesting an answer.');
                    return;
                }
                const formData = new FormData(form);
                const cardRequest = {
                    question: formData.get('question'),
                    answer: formData.get('answer'),
                };
                const response = await fetch(`${API_URL}/cards/suggest`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(cardRequest),
                });
                if (!response.ok) {
                    throw new Error(`Request failed: ${response.status} ${response.statusText}`);
                }
                const data = await response.json();
                const suggestionField = form.querySelector('[name="suggestion"]');
                if (suggestionField) {
                    suggestionField.value = data.suggestion || '';
                }
            },
        },
    ],
    fields: [
        {
            label: 'Deck ID',
            name: 'deckId',
            type: 'number',
            required: true,
            disabled: true,
        },
        {
            label: 'Question',
            name: 'question',
            type: 'textarea',
            required: true,
        },
        {
            label: 'Answer',
            name: 'answer',
            type: 'textarea',
            required: true,
        },
        {
            label: 'IA Answer Suggestion',
            name: 'suggestion',
            type: 'textarea',
            disabled: true,
        }
    ],
};

const REVIEW_MODAL_VALUES = {
    title: 'Review Card',
    submitButtonText: 'Submit',
    onSuccess: (review) => {
        document.getElementById("alert-container").innerHTML = `
        <dialog id="alert-dialog">
            <article>
                <header>
                    <button
                            aria-label="Close"
                            rel="prev"
                            data-target="alert-dialog"
                            onclick="REVIEW_MODAL_VALUES.onAlertClose(${review.deckId})"
                    ></button>
                    <p>
                        <strong>Card reviewed.</strong>
                    </p>
                </header>
                <h3>Score: ${review.score}</h3><br>
                <h5>Answer:<br><br> ${review.answer}</h5>
                ${review.suggestion != null ? `<br><br><h5>Suggestion:<br><br> ${review.suggestion}</h5>` : ''}
            </article>
        </dialog>`;
        const modal = document.getElementById('alert-dialog');
        openModal(modal, {}, SECTIONS.REVIEW, null, null);
    },
    onAlertClose: (deckId) => {
        const modal = document.getElementById('alert-dialog');
        closeModal(modal);
        setTimeout(() => {
            DECK_TABLE_ACTIONS.reviewDeck.action(deckId);
        }, animationDuration);
    },
    fields: [
        {
            label: 'Card ID',
            name: 'id',
            type: 'number',
            required: true,
            disabled: true,
        },
        {
            label: 'Question',
            name: 'question',
            type: 'textarea',
            disabled: true,
        },
        {
            label: 'Answer',
            name: 'answer',
            type: 'textarea',
            required: true,
        },
    ],
};