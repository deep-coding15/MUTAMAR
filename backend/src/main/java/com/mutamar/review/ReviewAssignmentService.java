package com.mutamar.review;

import com.mutamar.common.exception.ConflictException;
import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.Track;
import com.mutamar.conference.TrackRepository;
import com.mutamar.identity.*;
import com.mutamar.review.dto.ReviewAssignmentResponse;
import com.mutamar.common.exception.ConflictOfInterestException;
import com.mutamar.submission.Paper;
import com.mutamar.submission.PaperAuthor;
import com.mutamar.submission.PaperAuthorRepository;
import com.mutamar.submission.PaperRepository;
import com.mutamar.submission.PaperStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewAssignmentService {

    private final ReviewAssignmentRepository reviewAssignmentRepository;
    private final PaperRepository paperRepository;
    private final UserService userService;
    private final UserRoleAssignmentRepository userRoleAssignmentRepository;
    private final AuthorizationService authorizationService;
    private final PaperAuthorRepository paperAuthorRepository;
    private final TrackRepository trackRepository;

    /**
     * Le rôle est toujours choisi explicitement par l'appelant, jamais déduit automatiquement —
     * pour garder une trace claire de qui a l'autorité d'arbitrage sur quel papier, et éviter
     * qu'un meta-reviewer du track se retrouve investi de ce pouvoir sur un papier précis sans
     * décision consciente de l'organisateur.
     */
    @Transactional
    public ReviewAssignmentResponse assignReviewer(Long currentUserId, Long paperId,
                                                    Long reviewerId, Role role) {
        if (role != Role.REVIEWER && role != Role.META_REVIEWER) {
            throw new ValidationException("Role must be REVIEWER or META_REVIEWER");
        }

        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("Paper not found: " + paperId));

        Long trackId = paper.getTrack().getId();
        Long confId = paper.getTrack().getConference().getId();
        Long orgId = paper.getTrack().getConference().getOrganisation().getId();

        boolean isOrganiser = authorizationService.hasActiveRole(
                currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(
                currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);

        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to assign a reviewer");
        }

        if (authorizationService.isConferenceOrganiserOrChair(reviewerId, confId)) {
            throw new ConflictOfInterestException(
                    "Reviewer is organiser or chair of this conference and cannot evaluate its papers");
        }

        validateReviewerInPool(reviewerId, role, trackId);

        if (reviewAssignmentRepository.findByPaperIdAndReviewerId(paperId, reviewerId).isPresent()) {
            throw new ConflictException("A ReviewAssignment already exists for this paper and reviewer");
        }

        User reviewer = userService.getById(reviewerId);

        ReviewAssignment assignment = new ReviewAssignment();
        assignment.setPaper(paper);
        assignment.setReviewer(reviewer);
        assignment.setRole(role);

        Optional<String> coiReason = detectCoi(reviewerId, paper);
        if (coiReason.isPresent()) {
            assignment.setStatus(AssignmentStatus.COI_FLAGGED);
            assignment.setComment(coiReason.get());
        } else {
            assignment.setStatus(AssignmentStatus.INVITED);
        }

        if (paper.getStatus() == PaperStatus.SUBMITTED) {
            paper.setStatus(PaperStatus.UNDER_REVIEW);
            paperRepository.save(paper);
        }

        return ReviewAssignmentResponse.from(reviewAssignmentRepository.save(assignment));
    }

    @Transactional
    public ReviewAssignmentResponse acceptAssignment(Long currentUserId, Long assignmentId) {
        ReviewAssignment assignment = reviewAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        if (!assignment.getReviewer().getId().equals(currentUserId)) {
            throw new ForbiddenException("This assignment does not belong to you");
        }

        if (assignment.getStatus() != AssignmentStatus.INVITED) {
            throw new ValidationException("Assignment must be INVITED to accept");
        }

        assignment.setStatus(AssignmentStatus.ASSIGNED);
        return ReviewAssignmentResponse.from(reviewAssignmentRepository.save(assignment));
    }

    @Transactional
    public void refuseAssignment(Long currentUserId, Long assignmentId, String message) {
        ReviewAssignment assignment = reviewAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        if (!assignment.getReviewer().getId().equals(currentUserId)) {
            throw new ForbiddenException("This assignment does not belong to you");
        }

        if (assignment.getStatus() != AssignmentStatus.INVITED
                && assignment.getStatus() != AssignmentStatus.ASSIGNED) {
            throw new ValidationException("Assignment must be INVITED or ASSIGNED to refuse");
        }

        assignment.setStatus(AssignmentStatus.REFUSED);
        reviewAssignmentRepository.save(assignment);
    }

    @Transactional
    public ReviewAssignmentResponse submitReview(Long currentUserId, Long assignmentId,
                                                  Integer score, String comment) {
        ReviewAssignment assignment = reviewAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        if (!assignment.getReviewer().getId().equals(currentUserId)) {
            throw new ForbiddenException("This assignment does not belong to you");
        }

        if (assignment.getStatus() != AssignmentStatus.ASSIGNED) {
            throw new ValidationException("Assignment must be in ASSIGNED status to submit a review");
        }

        assignment.setScore(score);
        assignment.setComment(comment);
        assignment.setStatus(AssignmentStatus.SUBMITTED);

        return ReviewAssignmentResponse.from(reviewAssignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<ReviewAssignmentResponse> listMyAssignments(Long currentUserId) {
        return reviewAssignmentRepository.findByReviewerId(currentUserId).stream()
                .map(ReviewAssignmentResponse::from)
                .toList();
    }

    @Transactional
    public ReviewAssignmentResponse confirmAssignment(Long currentUserId, Long assignmentId) {
        ReviewAssignment assignment = reviewAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        requireOrgOrChair(currentUserId, assignment);

        if (assignment.getStatus() != AssignmentStatus.COI_FLAGGED) {
            throw new ValidationException("Assignment must be COI_FLAGGED to confirm");
        }

        assignment.setStatus(AssignmentStatus.INVITED);
        assignment.setComment(null);
        return ReviewAssignmentResponse.from(reviewAssignmentRepository.save(assignment));
    }

    @Transactional
    public void withdrawForCoi(Long currentUserId, Long assignmentId, String reason) {
        ReviewAssignment assignment = reviewAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        requireOrgOrChair(currentUserId, assignment);

        if (assignment.getStatus() != AssignmentStatus.COI_FLAGGED
                && assignment.getStatus() != AssignmentStatus.ASSIGNED
                && assignment.getStatus() != AssignmentStatus.SUBMITTED) {
            throw new ValidationException(
                    "Assignment must be COI_FLAGGED, ASSIGNED, or SUBMITTED to withdraw for COI");
        }

        assignment.setStatus(AssignmentStatus.WITHDRAWN_COI);
        assignment.setComment(reason);
        reviewAssignmentRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public List<ReviewAssignmentResponse> listFlaggedAssignmentsByTrack(Long currentUserId, Long trackId) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new ResourceNotFoundException("Track not found: " + trackId));

        Long confId = track.getConference().getId();
        Long orgId = track.getConference().getOrganisation().getId();

        boolean isOrganiser = authorizationService.hasActiveRole(
                currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(
                currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);

        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to view flagged assignments");
        }

        return reviewAssignmentRepository
                .findByPaperTrackIdAndStatus(trackId, AssignmentStatus.COI_FLAGGED)
                .stream()
                .map(ReviewAssignmentResponse::from)
                .toList();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Optional<String> detectCoi(Long reviewerId, Paper paper) {
        // Case (a): reviewer is a direct author of this paper — blocks strictly
        boolean isDirectAuthor = paper.getAuthors().stream()
                .anyMatch(a -> a.getUser() != null && reviewerId.equals(a.getUser().getId()));
        if (isDirectAuthor) {
            throw new ConflictOfInterestException(
                    "Reviewer is a direct author of this paper and cannot evaluate it");
        }

        // Case (b): same affiliation as at least one paper author (heuristic)
        List<PaperAuthor> reviewerHistory =
                paperAuthorRepository.findByUserIdOrderByPaperSubmittedAtDesc(reviewerId);
        if (!reviewerHistory.isEmpty()) {
            String reviewerAffiliation = reviewerHistory.get(0).getAffiliationName();
            if (reviewerAffiliation != null) {
                boolean sameAffiliation = paper.getAuthors().stream()
                        .anyMatch(a -> reviewerAffiliation.equalsIgnoreCase(a.getAffiliationName()));
                if (sameAffiliation) {
                    return Optional.of("Auto-flagged: matching affiliation");
                }
            }
        }

        // Case (c): reviewer has previously co-authored with at least one author of this paper
        Set<Long> coAuthorIds = paper.getAuthors().stream()
                .filter(a -> a.getUser() != null)
                .map(a -> a.getUser().getId())
                .collect(Collectors.toSet());
        if (!coAuthorIds.isEmpty()
                && paperAuthorRepository.existsPriorCoAuthorshipWith(reviewerId, paper.getId(), coAuthorIds)) {
            return Optional.of("Auto-flagged: prior co-authorship detected");
        }

        return Optional.empty();
    }

    private void requireOrgOrChair(Long userId, ReviewAssignment assignment) {
        Long confId = assignment.getPaper().getTrack().getConference().getId();
        Long orgId = assignment.getPaper().getTrack().getConference().getOrganisation().getId();
        boolean isOrganiser = authorizationService.hasActiveRole(
                userId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(
                userId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);
        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to perform this action");
        }
    }

    private void validateReviewerInPool(Long reviewerId, Role role, Long trackId) {
        Optional<UserRoleAssignment> assignment = userRoleAssignmentRepository
                .findByUserIdAndRoleAndScopeTypeAndScopeId(
                        reviewerId, role, ScopeType.TRACK, trackId);

        if (assignment.isEmpty()) {
            throw new ValidationException("Reviewer has no " + role + " assignment for this track");
        }

        UserRoleStatus currentStatus = assignment.get().getStatus();
        if (currentStatus == UserRoleStatus.ACTIVE) {
            return;
        }

        String errorMessage = switch (currentStatus) {
            case PENDING  -> "Reviewer has a pending invitation to join the reviewer pool for this track";
            case REVOKED  -> "Reviewer has been revoked from the reviewer pool for this track";
            case DECLINED -> "Reviewer has declined the invitation to join the reviewer pool for this track";
            case EXPIRED  -> "Reviewer's invitation to join the reviewer pool for this track has expired";
            default -> "Reviewer is not active in the pool. Current status: " + currentStatus;
        };
        throw new ValidationException(errorMessage);
    }
}
