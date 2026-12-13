package com.vgo.flashcards.review;

import com.vgo.flashcards.review.dto.CardAnalysisDecisionRequest;
import com.vgo.flashcards.review.dto.CardAnalysisResponse;
import com.vgo.flashcards.review.dto.CardAnalysisRunResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
    private final CardAnalysisService cardAnalysisService;

    public ReviewController(CardAnalysisService cardAnalysisService) {
        this.cardAnalysisService = cardAnalysisService;
    }

    @GetMapping("/analyses")
    public List<CardAnalysisResponse> getAnalyses(
            @RequestParam(defaultValue = "PENDING") CardAnalysisStatus status
    ) {
        return cardAnalysisService.findByStatus(status);
    }

    @PostMapping("/analyses/run")
    public CardAnalysisRunResponse runAnalysis() {
        CardAnalysisRunResult result = cardAnalysisService.analyzeEligibleCards();
        return new CardAnalysisRunResponse(result.analysesCreated(), result.generationFailures());
    }

    @PostMapping("/analyses/{analysisId}/accept")
    public CardAnalysisResponse acceptAnalysis(
            @PathVariable Long analysisId,
            @RequestBody(required = false) CardAnalysisDecisionRequest request
    ) {
        return cardAnalysisService.accept(
                analysisId,
                request == null ? null : request.acceptedAnswer()
        );
    }

    @PostMapping("/analyses/{analysisId}/reject")
    public CardAnalysisResponse rejectAnalysis(@PathVariable Long analysisId) {
        return cardAnalysisService.reject(analysisId);
    }
}
