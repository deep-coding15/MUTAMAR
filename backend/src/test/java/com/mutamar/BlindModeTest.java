package com.mutamar;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.conference.*;
import com.mutamar.conference.dto.TrackResponse;
import com.mutamar.identity.*;
import com.mutamar.review.ReviewAssignmentRepository;
import com.mutamar.submission.*;
import com.mutamar.submission.dto.PaperResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlindModeTest {

    // --- Mocks pour TrackService ---
    @Mock private TrackRepository trackRepository;
    @Mock private ConferenceRepository conferenceRepository;
    @Mock private ConferenceService conferenceService;
    @Mock private AuthorizationService authorizationService;
    @Mock private UserRoleAssignmentRepository userRoleAssignmentRepository;
    @Mock private UserService userService;

    @InjectMocks private TrackService trackService;

    // --- Mocks pour PaperService ---
    // TrackService est un @Mock ici pour être injecté dans PaperService (distinct du @InjectMocks ci-dessus)
    @Mock private TrackService trackServiceMock;
    @Mock private PaperRepository paperRepository;
    @Mock private SubThemeRepository subThemeRepository;
    @Mock private UserRepository userRepository;
    @Mock private ReviewAssignmentRepository reviewAssignmentRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks private PaperService paperService;

    private static final Long ORGANISER_ID = 1L;
    private static final Long REVIEWER_ID  = 2L;
    private static final Long ORG_ID       = 10L;
    private static final Long CONF_ID      = 20L;
    private static final Long TRACK_ID     = 30L;
    private static final Long PAPER_ID     = 40L;

    private Track doubleBlindTrack;
    private Paper paper;

    @BeforeEach
    void setUp() {
        Organisation org = new Organisation();
        org.setId(ORG_ID);

        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);

        doubleBlindTrack = new Track();
        doubleBlindTrack.setId(TRACK_ID);
        doubleBlindTrack.setConference(conference);
        doubleBlindTrack.setBlindMode(BlindMode.DOUBLE);

        PaperAuthor author1 = new PaperAuthor();
        author1.setId(1L);
        author1.setName("Alice Dupont");
        author1.setEmail("alice@example.com");
        author1.setAffiliationName("MIT");
        author1.setOrderAuthor(1);
        author1.setCorrespondant(true);

        PaperAuthor author2 = new PaperAuthor();
        author2.setId(2L);
        author2.setName("Bob Martin");
        author2.setEmail("bob@example.com");
        author2.setAffiliationName("Stanford");
        author2.setOrderAuthor(2);
        author2.setCorrespondant(false);

        paper = new Paper();
        paper.setId(PAPER_ID);
        paper.setTitle("A Great Paper");
        paper.setAbstractText("Abstract content");
        paper.setTrack(doubleBlindTrack);
        paper.setStatus(PaperStatus.UNDER_REVIEW);
        paper.getAuthors().add(author1);
        paper.getAuthors().add(author2);
    }

    // ---- PARTIE A : configureBlindMode ----

    @Test
    void configureBlindMode_shouldUpdateBlindMode_whenCalledByOrganiser() {
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(doubleBlindTrack));
        when(authorizationService.hasActiveRole(ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(true);
        when(trackRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TrackResponse response = trackService.configureBlindMode(ORGANISER_ID, TRACK_ID, BlindMode.DOUBLE);

        assertThat(response.getBlindMode()).isEqualTo(BlindMode.DOUBLE);
    }

    @Test
    void configureBlindMode_shouldFail_whenCalledByNonOrganiserNonChair() {
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(doubleBlindTrack));
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, CONF_ID))
                .thenReturn(false);

        assertThatThrownBy(() -> trackService.configureBlindMode(REVIEWER_ID, TRACK_ID, BlindMode.DOUBLE))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Must be ORGANISER or CHAIR_CONFERENCE");
    }

    // ---- PARTIE B : anonymisation double-blind ----

    @Test
    void getPaper_shouldAnonymizeAuthors_whenTrackIsDoubleBlindAndRequesterIsReviewer() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, CONF_ID))
                .thenReturn(false);
        when(reviewAssignmentRepository.existsByPaperIdAndReviewerIdAndStatusIn(
                        anyLong(), anyLong(), any(Collection.class)))
                .thenReturn(true);

        PaperResponse response = paperService.getPaper(REVIEWER_ID, PAPER_ID);

        assertThat(response.getAuthors()).hasSize(2);
        response.getAuthors().forEach(a -> {
            assertThat(a.name()).isNull();
            assertThat(a.email()).isNull();
            assertThat(a.affiliationName()).isNull();
            assertThat(a.userId()).isNull();
            assertThat(a.isCorrespondant()).isNull();
            assertThat(a.orderAuthor()).isPositive();
        });
    }

    @Test
    void getPaper_shouldShowFullAuthors_whenTrackIsDoubleBlindAndRequesterIsOrganiser() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(ORGANISER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(true);

        PaperResponse response = paperService.getPaper(ORGANISER_ID, PAPER_ID);

        assertThat(response.getAuthors()).hasSize(2);
        PaperResponse.AuthorSummary first = response.getAuthors().get(0);
        assertThat(first.name()).isEqualTo("Alice Dupont");
        assertThat(first.email()).isEqualTo("alice@example.com");
        assertThat(first.affiliationName()).isEqualTo("MIT");
        assertThat(first.isCorrespondant()).isTrue();
    }

    @Test
    void getPaper_shouldShowFullAuthors_whenTrackIsSimpleBlindAndRequesterIsReviewer() {
        doubleBlindTrack.setBlindMode(BlindMode.SIMPLE);

        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, CONF_ID))
                .thenReturn(false);
        when(reviewAssignmentRepository.existsByPaperIdAndReviewerIdAndStatusIn(
                        anyLong(), anyLong(), any(Collection.class)))
                .thenReturn(true);

        PaperResponse response = paperService.getPaper(REVIEWER_ID, PAPER_ID);

        assertThat(response.getAuthors()).hasSize(2);
        assertThat(response.getAuthors().get(0).name()).isEqualTo("Alice Dupont");
        assertThat(response.getAuthors().get(0).email()).isEqualTo("alice@example.com");
    }

    @Test
    void getPaper_shouldFail_whenUserHasNoAccess() {
        Long unknownUserId = 99L;

        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(unknownUserId, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);
        when(authorizationService.hasActiveRole(unknownUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, CONF_ID))
                .thenReturn(false);
        when(reviewAssignmentRepository.existsByPaperIdAndReviewerIdAndStatusIn(
                        anyLong(), anyLong(), any(Collection.class)))
                .thenReturn(false);

        assertThatThrownBy(() -> paperService.getPaper(unknownUserId, PAPER_ID))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void getPaper_shouldFail_whenReviewerAssignmentIsWithdrawnForCoi() {
        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);
        when(authorizationService.hasActiveRole(REVIEWER_ID, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, CONF_ID))
                .thenReturn(false);
        // L'assignation existe mais est WITHDRAWN_COI — hors des statuts actifs, la requête renvoie false
        when(reviewAssignmentRepository.existsByPaperIdAndReviewerIdAndStatusIn(
                        anyLong(), anyLong(), any(Collection.class)))
                .thenReturn(false);

        assertThatThrownBy(() -> paperService.getPaper(REVIEWER_ID, PAPER_ID))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Access denied");
    }
}
