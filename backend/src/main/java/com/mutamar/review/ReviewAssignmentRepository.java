package com.mutamar.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewAssignmentRepository extends JpaRepository<ReviewAssignment, Long> {

    Optional<ReviewAssignment> findByPaperIdAndReviewerId(Long paperId, Long reviewerId);

    List<ReviewAssignment> findByReviewerId(Long reviewerId);

    List<ReviewAssignment> findByPaperTrackIdAndStatus(Long trackId, AssignmentStatus status);

    boolean existsByPaperIdAndStatus(Long paperId, AssignmentStatus status);
}
