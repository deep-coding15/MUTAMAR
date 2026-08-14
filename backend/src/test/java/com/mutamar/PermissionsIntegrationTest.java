package com.mutamar;

import com.mutamar.common.exception.ConflictOfInterestException;
import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.conference.*;
import com.mutamar.conference.dto.CreateConferenceRequest;
import com.mutamar.identity.*;
import com.mutamar.review.*;
import com.mutamar.submission.*;
import com.mutamar.submission.dto.AuthorInput;
import com.mutamar.submission.dto.SubmitPaperRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Tests de non-régression transverses sur les règles de permissions (RF-03, RF-10, étapes 4 et 9).
 * Ces règles sont déjà couvertes individuellement dans leurs modules respectifs ;
 * ce fichier les regroupe pour détecter rapidement toute régression.
 */
@ExtendWith(MockitoExtension.class)
class PermissionsIntegrationTest {

    // --- Mocks partagés ---
    @Mock private AuthorizationService authorizationService;
    @Mock private ConferenceRepository conferenceRepository;
    @Mock private OrganisationRepository organisationRepository;
    @Mock private TrackRepository trackRepository;
    @Mock private PaperRepository paperRepository;
    @Mock private UserRepository userRepository;
    @Mock private SubThemeRepository subThemeRepository;
    @Mock private ReviewAssignmentRepository reviewAssignmentRepository;
    @Mock private UserRoleAssignmentRepository userRoleAssignmentRepository;
    @Mock private PaperAuthorRepository paperAuthorRepository;
    @Mock private TrackService trackService;
    @Mock private UserService userService;
    @Mock private NotificationService notificationService;

    @InjectMocks private ConferenceService conferenceService;
    @InjectMocks private PaperService paperService;
    @InjectMocks private ReviewAssignmentService reviewAssignmentService;

    private static final Long USER_ID     = 1L;
    private static final Long REVIEWER_ID = 2L;
    private static final Long ORG_ID      = 10L;
    private static final Long CONF_ID     = 20L;
    private static final Long TRACK_ID    = 30L;
    private static final Long PAPER_ID    = 40L;
    private static final Long ASSIGNMENT_ID = 60L;

    // --- RF-10 : un reviewer ne peut pas accéder aux assignments d'un autre ---

    @Test
    void reviewer_cannotRefuseAssignmentBelongingToAnotherReviewer() {
        User owner = new User();
        owner.setId(REVIEWER_ID);

        ReviewAssignment assignment = new ReviewAssignment();
        assignment.setId(ASSIGNMENT_ID);
        assignment.setReviewer(owner);
        assignment.setStatus(AssignmentStatus.ASSIGNED);

        when(reviewAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() ->
                reviewAssignmentService.refuseAssignment(USER_ID, ASSIGNMENT_ID, "Not interested"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("does not belong to you");
    }

    @Test
    void reviewer_cannotSubmitReviewOnAssignmentBelongingToAnotherReviewer() {
        User owner = new User();
        owner.setId(REVIEWER_ID);

        ReviewAssignment assignment = new ReviewAssignment();
        assignment.setId(ASSIGNMENT_ID);
        assignment.setReviewer(owner);
        assignment.setStatus(AssignmentStatus.ASSIGNED);

        when(reviewAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() ->
                reviewAssignmentService.submitReview(USER_ID, ASSIGNMENT_ID, 3, "Nice paper"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("does not belong to you");
    }

    // --- Étape 4 : un utilisateur sans rôle actif ne peut pas créer de conférence ---

    @Test
    void userWithoutOrgRole_cannotCreateConference() {
        Organisation org = new Organisation();
        org.setId(ORG_ID);
        when(organisationRepository.findById(ORG_ID)).thenReturn(Optional.of(org));
        when(authorizationService.hasActiveRole(USER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(false);

        CreateConferenceRequest request = new CreateConferenceRequest();
        request.setTitle("My Conference");

        assertThatThrownBy(() -> conferenceService.create(USER_ID, ORG_ID, request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Must be ORGANISER");
    }

    // --- RF-03 : un organiser/chair ne peut pas soumettre de paper ---

    @Test
    void organiser_cannotSubmitPaperToOwnConference() {
        Organisation org = new Organisation();
        org.setId(ORG_ID);
        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);
        Track track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);

        User organiser = new User();
        organiser.setId(USER_ID);
        organiser.setEmail("organiser@test.com");

        when(trackService.isCfpOpen(TRACK_ID)).thenReturn(true);
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(userRepository.findByEmail("organiser@test.com")).thenReturn(Optional.of(organiser));
        when(authorizationService.isConferenceOrganiserOrChair(USER_ID, CONF_ID)).thenReturn(true);

        AuthorInput authorInput = new AuthorInput();
        authorInput.setName("Organiser Name");
        authorInput.setEmail("organiser@test.com");

        SubmitPaperRequest request = new SubmitPaperRequest();
        request.setTitle("My Paper");
        request.setAbstractText("Abstract");
        request.setAuthors(new ArrayList<>(List.of(authorInput)));
        request.setSubThemeIds(new ArrayList<>());

        assertThatThrownBy(() -> paperService.submit("organiser@test.com", TRACK_ID, request))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("organiser or chair");
    }

    // --- RF-03 / Étape 9 : un organiser qui est auteur ne peut pas décider ---

    @Test
    void organiserWhoIsAuthor_cannotDecideOnOwnPaper() {
        User organiser = new User();
        organiser.setId(USER_ID);

        Organisation org = new Organisation();
        org.setId(ORG_ID);
        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);
        Track track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);

        Paper paper = new Paper();
        paper.setId(PAPER_ID);
        paper.setTrack(track);

        PaperAuthor authorEntry = new PaperAuthor();
        authorEntry.setUser(organiser);
        paper.getAuthors().add(authorEntry);

        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(USER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> paperService.decide(USER_ID, PAPER_ID, PaperStatus.ACCEPTED, null))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("author of this paper");
    }

    // --- RF-03 : un organiser/chair ne peut pas être assigné reviewer ---

    @Test
    void organiserOrChair_cannotBeAssignedAsReviewer() {
        Organisation org = new Organisation();
        org.setId(ORG_ID);
        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);
        Track track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);

        Paper paper = new Paper();
        paper.setId(PAPER_ID);
        paper.setTrack(track);

        when(paperRepository.findById(PAPER_ID)).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(USER_ID, Role.ORGANISER, ScopeType.ORGANISATION, ORG_ID))
                .thenReturn(true);
        when(authorizationService.isConferenceOrganiserOrChair(REVIEWER_ID, CONF_ID)).thenReturn(true);

        assertThatThrownBy(() ->
                reviewAssignmentService.assignReviewer(USER_ID, PAPER_ID, REVIEWER_ID, Role.REVIEWER))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("organiser or chair");
    }
}
