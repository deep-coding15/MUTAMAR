package com.mutamar.review;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.Conference;
import com.mutamar.conference.TrackRepository;
import com.mutamar.review.exception.ConflictOfInterestException;
import com.mutamar.conference.Track;
import com.mutamar.identity.*;
import com.mutamar.submission.Paper;
import com.mutamar.review.dto.ReviewAssignmentResponse;
import com.mutamar.submission.PaperAuthor;
import com.mutamar.submission.PaperAuthorRepository;
import com.mutamar.submission.PaperRepository;
import com.mutamar.submission.PaperStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewAssignmentServiceTest {

    @Mock private ReviewAssignmentRepository reviewAssignmentRepository;
    @Mock private PaperRepository paperRepository;
    @Mock private UserService userService;
    @Mock private UserRoleAssignmentRepository userRoleAssignmentRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private PaperAuthorRepository paperAuthorRepository;
    @Mock private TrackRepository trackRepository;

    @InjectMocks
    private ReviewAssignmentService reviewAssignmentService;

    private static final Long ORGANISER_ID = 1L;
    private static final Long REVIEWER_ID  = 2L;
    private static final Long OTHER_USER_ID = 3L;
    private static final Long PAPER_ID     = 10L;
    private static final Long TRACK_ID     = 20L;
    private static final Long CONF_ID      = 30L;
    private static final Long ORG_ID       = 40L;
    private static final Long ASSIGNMENT_ID = 100L;

    private Paper paper;
    private User reviewer;

    @BeforeEach
    void setUp() {
        com.mutamar.conference.Organisation org = new com.mutamar.conference.Organisation();
        org.setId(ORG_ID);

        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);

        Track track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);

        paper = new Paper();
        paper.setId(PAPER_ID);
        paper.setTitle("Test Paper");
        paper.setStatus(PaperStatus.SUBMITTED);
        paper.setTrack(track);

        reviewer = new User();
        reviewer.setId(REVIEWER_ID);
        reviewer.setName("Reviewer Name");
    }

    @Test
    void assignReviewer_shouldFail_whenReviewerNotInActivePool() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        // reviewer has no REVIEWER assignment for this track
        when(userRoleAssignmentRepository.findByUserIdAndRoleAndScopeTypeAndScopeId(
                REVIEWER_ID, Role.REVIEWER, ScopeType.TRACK, TRACK_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                reviewAssignmentService.assignReviewer(ORGANISER_ID, PAPER_ID, REVIEWER_ID, Role.REVIEWER))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("no REVIEWER assignment for this track");

        verify(reviewAssignmentRepository, never()).save(any());
    }

    @Test
    void assignReviewer_shouldFail_whenReviewerNotInActiveMetaReviewerPool() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        // reviewer has no META_REVIEWER assignment for this track
        when(userRoleAssignmentRepository.findByUserIdAndRoleAndScopeTypeAndScopeId(
                REVIEWER_ID, Role.META_REVIEWER, ScopeType.TRACK, TRACK_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                reviewAssignmentService.assignReviewer(ORGANISER_ID, PAPER_ID, REVIEWER_ID, Role.META_REVIEWER))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("no META_REVIEWER assignment for this track");

        verify(reviewAssignmentRepository, never()).save(any());
    }

    @Test
    void assignReviewer_shouldFail_whenReviewerIsChairOfConference() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        when(authorizationService.isConferenceOrganiserOrChair(REVIEWER_ID, CONF_ID)).thenReturn(true);

        assertThatThrownBy(() ->
                reviewAssignmentService.assignReviewer(ORGANISER_ID, PAPER_ID, REVIEWER_ID, Role.REVIEWER))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("organiser or chair");

        verify(reviewAssignmentRepository, never()).save(any());
    }

    // --- RF-COI: detectCoi tests ---

    @Test
    void assignReviewer_shouldFail_whenReviewerIsDirectAuthorOfPaper() {
        stubPreChecksForDetectCoi();
        User reviewerUser = new User();
        reviewerUser.setId(REVIEWER_ID);
        PaperAuthor directAuthor = new PaperAuthor();
        directAuthor.setUser(reviewerUser);
        paper.getAuthors().add(directAuthor);

        assertThatThrownBy(() ->
                reviewAssignmentService.assignReviewer(ORGANISER_ID, PAPER_ID, REVIEWER_ID, Role.REVIEWER))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("direct author");

        verify(reviewAssignmentRepository, never()).save(any());
    }

    @Test
    void assignReviewer_shouldFlag_whenReviewerHasSameAffiliationAsAuthor() {
        stubPreChecksForDetectCoi();
        PaperAuthor paperAuthor = new PaperAuthor();
        paperAuthor.setAffiliationName("MIT");
        paper.getAuthors().add(paperAuthor);

        PaperAuthor reviewerPastEntry = new PaperAuthor();
        reviewerPastEntry.setAffiliationName("MIT");
        when(paperAuthorRepository.findByUserIdOrderByPaperSubmittedAtDesc(REVIEWER_ID))
                .thenReturn(List.of(reviewerPastEntry));

        when(reviewAssignmentRepository.save(any(ReviewAssignment.class))).thenAnswer(inv -> {
            ReviewAssignment a = inv.getArgument(0);
            a.setId(ASSIGNMENT_ID);
            return a;
        });

        ReviewAssignmentResponse response = reviewAssignmentService
                .assignReviewer(ORGANISER_ID, PAPER_ID, REVIEWER_ID, Role.REVIEWER);

        verify(reviewAssignmentRepository).save(argThat(a ->
                a.getStatus() == AssignmentStatus.COI_FLAGGED
                        && a.getComment().contains("matching affiliation")));
        assertThat(response.status()).isEqualTo(AssignmentStatus.COI_FLAGGED);
    }

    @Test
    void confirmAssignment_shouldTransitionToInvited_whenStatusIsCoiFlagged() {
        ReviewAssignment assignment = buildAssignmentWithStatus(AssignmentStatus.COI_FLAGGED);
        when(reviewAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        when(reviewAssignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReviewAssignmentResponse response =
                reviewAssignmentService.confirmAssignment(ORGANISER_ID, ASSIGNMENT_ID);

        assertThat(response.status()).isEqualTo(AssignmentStatus.INVITED);
        assertThat(response.comment()).isNull();
    }

    @Test
    void withdrawForCoi_shouldTransitionToWithdrawnCoi_whenStatusIsAssigned() {
        ReviewAssignment assignment = buildAssignmentWithStatus(AssignmentStatus.ASSIGNED);
        when(reviewAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        when(reviewAssignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reviewAssignmentService.withdrawForCoi(ORGANISER_ID, ASSIGNMENT_ID, "Late COI discovered");

        verify(reviewAssignmentRepository).save(argThat(a ->
                a.getStatus() == AssignmentStatus.WITHDRAWN_COI
                        && "Late COI discovered".equals(a.getComment())));
    }

    // --- existing test ---

    @Test
    void submitReview_shouldFail_whenAssignmentBelongsToAnotherReviewer() {
        User actualReviewer = new User();
        actualReviewer.setId(REVIEWER_ID);

        ReviewAssignment assignment = new ReviewAssignment();
        assignment.setId(ASSIGNMENT_ID);
        assignment.setReviewer(actualReviewer);
        assignment.setStatus(AssignmentStatus.ASSIGNED);

        when(reviewAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() ->
                reviewAssignmentService.submitReview(OTHER_USER_ID, ASSIGNMENT_ID, 3, "Good paper"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("does not belong to you");

        verify(reviewAssignmentRepository, never()).save(any());
    }

    // ---- helpers ----

    /** Stubs all checks that run BEFORE detectCoi in assignReviewer. */
    private void stubPreChecksForDetectCoi() {
        UserRoleAssignment activePool = new UserRoleAssignment();
        activePool.setStatus(UserRoleStatus.ACTIVE);

        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(
                ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID)).thenReturn(true);
        when(authorizationService.isConferenceOrganiserOrChair(REVIEWER_ID, CONF_ID)).thenReturn(false);
        when(userRoleAssignmentRepository.findByUserIdAndRoleAndScopeTypeAndScopeId(
                REVIEWER_ID, Role.REVIEWER, ScopeType.TRACK, TRACK_ID))
                .thenReturn(Optional.of(activePool));
        when(reviewAssignmentRepository.findByPaperIdAndReviewerId(PAPER_ID, REVIEWER_ID))
                .thenReturn(Optional.empty());
        when(userService.getById(REVIEWER_ID)).thenReturn(reviewer);
    }

    private ReviewAssignment buildAssignmentWithStatus(AssignmentStatus status) {
        com.mutamar.conference.Organisation org = new com.mutamar.conference.Organisation();
        org.setId(ORG_ID);
        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);
        Track track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);
        Paper p = new Paper();
        p.setId(PAPER_ID);
        p.setTitle("Test Paper");
        p.setTrack(track);

        ReviewAssignment a = new ReviewAssignment();
        a.setId(ASSIGNMENT_ID);
        a.setStatus(status);
        a.setPaper(p);
        a.setReviewer(reviewer);
        a.setRole(Role.REVIEWER);
        return a;
    }
}
