package com.mutamar.review;

import com.mutamar.identity.User;
import com.mutamar.identity.UserService;
import com.mutamar.review.dto.AssignReviewerRequest;
import com.mutamar.review.dto.RefuseAssignmentRequest;
import com.mutamar.review.dto.ReviewAssignmentResponse;
import com.mutamar.review.dto.SubmitReviewRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReviewAssignmentController {

    private final ReviewAssignmentService reviewAssignmentService;
    private final UserService userService;

    @PostMapping("/api/papers/{paperId}/reviewers/{reviewerId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewAssignmentResponse assignReviewer(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long paperId,
            @PathVariable Long reviewerId,
            @Valid @RequestBody AssignReviewerRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return reviewAssignmentService.assignReviewer(current.getId(), paperId, reviewerId, request.getRole());
    }

    @PostMapping("/api/review-assignments/{id}/refuse")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refuse(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestBody(required = false) RefuseAssignmentRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        String message = request != null ? request.getMessage() : null;
        reviewAssignmentService.refuseAssignment(current.getId(), id, message);
    }

    @PostMapping("/api/review-assignments/{id}/submit")
    public ReviewAssignmentResponse submit(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody SubmitReviewRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return reviewAssignmentService.submitReview(current.getId(), id, request.getScore(), request.getComment());
    }

    @GetMapping("/api/review-assignments/me")
    public List<ReviewAssignmentResponse> myAssignments(
            @AuthenticationPrincipal UserDetails userDetails) {
        User current = userService.getByEmail(userDetails.getUsername());
        return reviewAssignmentService.listMyAssignments(current.getId());
    }
}
