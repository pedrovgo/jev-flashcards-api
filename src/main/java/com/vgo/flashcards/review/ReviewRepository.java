package com.vgo.flashcards.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByCard_IdAndIdGreaterThanAndSnapshotExactTrueOrderByIdAsc(Long cardId, Long reviewId);

    List<Review> findByCard_IdAndSnapshotExactTrueOrderByIdDesc(Long cardId, Pageable pageable);
}
