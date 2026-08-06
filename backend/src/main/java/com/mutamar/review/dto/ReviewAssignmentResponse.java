package com.mutamar.review.dto;

import com.mutamar.identity.Role;
import com.mutamar.review.AssignmentStatus;
import com.mutamar.review.ReviewAssignment;

public record ReviewAssignmentResponse(
        Long id,
        Long paperId,
        String paperTitle,
        Long reviewerId,
        String reviewerName,
        AssignmentStatus status,
        Role role,
        Integer score,
        String comment
) {
    public static ReviewAssignmentResponse from(ReviewAssignment a) {
        return new ReviewAssignmentResponse(
                a.getId(),
                a.getPaper().getId(),
                a.getPaper().getTitle(),
                a.getReviewer().getId(),
                a.getReviewer().getName(),
                a.getStatus(),
                a.getRole(),
                a.getScore(),
                a.getComment()
        );
    }
}
