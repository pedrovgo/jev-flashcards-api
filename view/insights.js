const loadStudyInsights = async () => {
    showSection(SECTIONS.INSIGHTS);
    const status = document.getElementById('insights-status');
    const list = document.getElementById('insights-list');
    status.textContent = 'Loading pending analyses...';
    list.replaceChildren();

    try {
        const response = await request(`${API_URL}/reviews/analyses?status=PENDING`);
        const analyses = await response.json();
        renderStudyInsights(analyses, list);
        status.textContent = analyses.length
            ? `${analyses.length} pending insight(s).`
            : 'No pending insights.';
    } catch (error) {
        status.textContent = `Could not load insights: ${error.message}`;
    }
};

const runStudyAnalysis = async () => {
    const status = document.getElementById('insights-status');
    const runButton = document.querySelector('#insights-section button');
    runButton.disabled = true;
    status.textContent = 'Analyzing eligible cards...';

    try {
        const response = await request(`${API_URL}/reviews/analyses/run`, {method: 'POST'});
        const result = await response.json();
        await loadStudyInsights();
        status.textContent = `${result.analysesCreated} new insight(s) generated; ${result.generationFailures} failed.`;
    } catch (error) {
        status.textContent = `Could not run analysis: ${error.message}`;
    } finally {
        runButton.disabled = false;
    }
};

const renderStudyInsights = (analyses, list) => {
    analyses.forEach(analysis => list.appendChild(createStudyInsight(analysis)));
};

const createStudyInsight = (analysis) => {
    const article = document.createElement('article');
    const heading = document.createElement('h4');
    heading.textContent = `Card ${analysis.cardId}: ${analysis.question}`;
    article.appendChild(heading);

    addInsightText(article, 'Reference answer at analysis time', analysis.expectedAnswer);
    addInsightText(article, 'Reference assessment', analysis.referenceAssessment.replaceAll('_', ' '));
    addInsightText(article, 'Summary', analysis.summary);

    if (analysis.referenceAssessment === 'UPDATE_RECOMMENDED') {
        const label = document.createElement('label');
        label.textContent = 'Proposed answer (editable before acceptance)';
        const answerInput = document.createElement('textarea');
        answerInput.value = analysis.proposedAnswer;
        label.appendChild(answerInput);
        article.appendChild(label);
        article.appendChild(createDecisionButtons(analysis, answerInput));
        return article;
    }

    article.appendChild(createDecisionButtons(analysis, null));
    return article;
};

const createDecisionButtons = (analysis, answerInput) => {
    const container = document.createElement('div');
    container.classList.add('grid');

    const acceptButton = document.createElement('button');
    acceptButton.type = 'button';
    acceptButton.textContent = analysis.referenceAssessment === 'UPDATE_RECOMMENDED'
        ? 'Accept answer and insight'
        : 'Keep answer and insight';
    acceptButton.addEventListener('click', async () => {
        await decideStudyInsight(analysis.id, 'accept', answerInput?.value ?? null);
    });

    const rejectButton = document.createElement('button');
    rejectButton.type = 'button';
    rejectButton.className = 'secondary';
    rejectButton.textContent = 'Reject insight';
    rejectButton.addEventListener('click', async () => {
        await decideStudyInsight(analysis.id, 'reject');
    });

    container.append(acceptButton, rejectButton);
    return container;
};

const decideStudyInsight = async (analysisId, decision, acceptedAnswer = null) => {
    const status = document.getElementById('insights-status');
    try {
        const options = {method: 'POST'};
        if (decision === 'accept') {
            options.headers = {'Content-Type': 'application/json'};
            options.body = JSON.stringify({acceptedAnswer});
        }
        await request(`${API_URL}/reviews/analyses/${analysisId}/${decision}`, options);
        await loadStudyInsights();
    } catch (error) {
        status.textContent = `Could not ${decision} insight: ${error.message}`;
    }
};

const addInsightText = (parent, label, value) => {
    const paragraph = document.createElement('p');
    const title = document.createElement('strong');
    title.textContent = `${label}: `;
    paragraph.append(title, document.createTextNode(value ?? ''));
    parent.appendChild(paragraph);
};
