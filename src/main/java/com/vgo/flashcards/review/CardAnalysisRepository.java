package com.vgo.flashcards.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CardAnalysisRepository extends JpaRepository<CardAnalysis, Long> {
    Optional<CardAnalysis> findTopByCard_IdOrderBySourceReviewThroughIdDesc(Long cardId);

    List<CardAnalysis> findByStatusOrderByGeneratedAtAsc(CardAnalysisStatus status);
}
