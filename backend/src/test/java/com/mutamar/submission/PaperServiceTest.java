package com.mutamar.submission;

import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.Conference;
import com.mutamar.conference.Organisation;
import com.mutamar.conference.SubTheme;
import com.mutamar.conference.SubThemeRepository;
import com.mutamar.conference.Track;
import com.mutamar.conference.TrackRepository;
import com.mutamar.conference.TrackService;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.Role;
import com.mutamar.identity.ScopeType;
import com.mutamar.identity.User;
import com.mutamar.identity.UserRepository;
import com.mutamar.review.AssignmentStatus;
import com.mutamar.review.ReviewAssignmentRepository;
import com.mutamar.submission.dto.AuthorInput;
import com.mutamar.submission.dto.PaperResponse;
import com.mutamar.submission.dto.SubmitPaperRequest;
import com.mutamar.submission.exception.CfpClosedException;
import com.mutamar.submission.exception.ConflictOfInterestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaperServiceTest {

    @Mock private PaperRepository paperRepository;
    @Mock private TrackService trackService;
    @Mock private TrackRepository trackRepository;
    @Mock private SubThemeRepository subThemeRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private ReviewAssignmentRepository reviewAssignmentRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private PaperService paperService;

    private static final Long TRACK_ID = 10L;
    private static final Long CONF_ID  = 5L;

    private Track track;
    private SubTheme subThemeA;
    private SubTheme subThemeB;
    private SubTheme foreignSubTheme;

    @BeforeEach
    void setUp() {
        subThemeA = new SubTheme();
        subThemeA.setId(1L);
        subThemeA.setName("AI Ethics");

        subThemeB = new SubTheme();
        subThemeB.setId(2L);
        subThemeB.setName("NLP");

        foreignSubTheme = new SubTheme();
        foreignSubTheme.setId(99L);
        foreignSubTheme.setName("Other Track SubTheme");

        Organisation org = new Organisation();
        org.setId(3L);

        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);

        track = new Track();
        track.setId(TRACK_ID);
        track.setConference(conference);
        List<SubTheme> trackSubThemes = new ArrayList<>();
        trackSubThemes.add(subThemeA);
        trackSubThemes.add(subThemeB);
        track.setSubThemes(trackSubThemes);
    }

    @Test
    void submit_shouldReject_whenSubThemeDoesNotBelongToTrack() {
        when(trackService.isCfpOpen(10L)).thenReturn(true);
        when(trackRepository.findById(10L)).thenReturn(Optional.of(track));
        when(subThemeRepository.findAllById(List.of(99L))).thenReturn(List.of(foreignSubTheme));

        SubmitPaperRequest request = buildRequest("author@test.com", List.of(99L));

        assertThatThrownBy(() -> paperService.submit("author@test.com", 10L, request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("does not belong to track");

        verify(paperRepository, never()).save(any());
    }

    @Test
    void submit_shouldLinkPaperAuthorToUser_whenEmailMatchesExistingAccount() {
        User existingUser = new User();
        existingUser.setId(42L);
        existingUser.setEmail("known@example.com");

        when(trackService.isCfpOpen(10L)).thenReturn(true);
        when(trackRepository.findById(10L)).thenReturn(Optional.of(track));
        when(subThemeRepository.findAllById(List.of(1L))).thenReturn(List.of(subThemeA));
        when(userRepository.findByEmail("known@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.findByEmail("coauthor@example.com")).thenReturn(Optional.empty());

        Paper savedPaper = new Paper();
        savedPaper.setId(100L);
        savedPaper.setTitle("Test Paper");
        savedPaper.setAbstractText("Abstract");
        savedPaper.setTrack(track);
        savedPaper.setStatus(PaperStatus.SUBMITTED);
        savedPaper.setSubThemes(List.of(subThemeA));
        savedPaper.setAuthors(new ArrayList<>());
        when(paperRepository.save(any(Paper.class))).thenAnswer(inv -> {
            Paper p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        SubmitPaperRequest request = buildRequest("known@example.com", List.of(1L));
        AuthorInput coAuthor = new AuthorInput();
        coAuthor.setName("Co Author");
        coAuthor.setEmail("coauthor@example.com");
        request.getAuthors().add(coAuthor);

        paperService.submit("known@example.com", 10L, request);

        verify(paperRepository).save(argThat(paper -> {
            PaperAuthor first = paper.getAuthors().get(0);
            PaperAuthor second = paper.getAuthors().get(1);
            return first.getUser() != null
                    && first.getUser().getId().equals(42L)
                    && second.getUser() == null;
        }));
    }

    @Test
    void submit_shouldFail_whenSubmittingUserIsOrganiserOfConference() {
        User organiser = new User();
        organiser.setId(7L);
        organiser.setEmail("organiser@test.com");

        when(trackService.isCfpOpen(TRACK_ID)).thenReturn(true);
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(userRepository.findByEmail("organiser@test.com")).thenReturn(Optional.of(organiser));
        when(authorizationService.isConferenceOrganiserOrChair(7L, CONF_ID)).thenReturn(true);

        SubmitPaperRequest request = buildRequest("organiser@test.com", List.of(1L));

        assertThatThrownBy(() -> paperService.submit("organiser@test.com", TRACK_ID, request))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("You are organiser or chair");

        verify(paperRepository, never()).save(any());
    }

    @Test
    void submit_shouldFail_whenCorrespondingAuthorIsChairOfConference() {
        User chair = new User();
        chair.setId(9L);
        chair.setEmail("chair@test.com");

        when(trackService.isCfpOpen(TRACK_ID)).thenReturn(true);
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(userRepository.findByEmail("submitter@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("chair@test.com")).thenReturn(Optional.of(chair));
        when(authorizationService.isConferenceOrganiserOrChair(9L, CONF_ID)).thenReturn(true);

        AuthorInput submitterInput = new AuthorInput();
        submitterInput.setName("Submitter");
        submitterInput.setEmail("submitter@test.com");

        AuthorInput chairInput = new AuthorInput();
        chairInput.setName("Chair");
        chairInput.setEmail("chair@test.com");
        chairInput.setIsCorrespondant(true);

        SubmitPaperRequest request = new SubmitPaperRequest();
        request.setTitle("Test Paper");
        request.setAbstractText("An abstract");
        request.setAuthors(new ArrayList<>(List.of(submitterInput, chairInput)));
        request.setSubThemeIds(List.of(1L));

        assertThatThrownBy(() -> paperService.submit("submitter@test.com", TRACK_ID, request))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("corresponding author is organiser or chair");

        verify(paperRepository, never()).save(any());
    }

    @Test
    void submit_shouldSucceed_whenNonCorrespondingCoAuthorIsOrganiser() {
        User correspondent = new User();
        correspondent.setId(8L);
        correspondent.setEmail("author@test.com");

        when(trackService.isCfpOpen(TRACK_ID)).thenReturn(true);
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(subThemeRepository.findAllById(List.of(1L))).thenReturn(List.of(subThemeA));
        when(userRepository.findByEmail("author@test.com")).thenReturn(Optional.of(correspondent));
        when(authorizationService.isConferenceOrganiserOrChair(8L, CONF_ID)).thenReturn(false);
        when(paperRepository.save(any(Paper.class))).thenAnswer(inv -> {
            Paper p = inv.getArgument(0);
            p.setId(200L);
            return p;
        });

        SubmitPaperRequest request = buildRequest("author@test.com", List.of(1L));
        AuthorInput coOrganiser = new AuthorInput();
        coOrganiser.setName("Co-Organiser");
        coOrganiser.setEmail("coorganiser@test.com");
        request.getAuthors().add(coOrganiser);

        paperService.submit("author@test.com", TRACK_ID, request);

        verify(paperRepository).save(any());
    }

    @Test
    void submit_shouldDefaultToFirstAuthor_whenNoCorrespondantExplicit() {
        User firstAuthorUser = new User();
        firstAuthorUser.setId(10L);
        firstAuthorUser.setEmail("first@test.com");

        when(trackService.isCfpOpen(TRACK_ID)).thenReturn(true);
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(subThemeRepository.findAllById(List.of(1L))).thenReturn(List.of(subThemeA));
        when(userRepository.findByEmail("first@test.com")).thenReturn(Optional.of(firstAuthorUser));
        when(authorizationService.isConferenceOrganiserOrChair(10L, CONF_ID)).thenReturn(false);
        when(paperRepository.save(any(Paper.class))).thenAnswer(inv -> {
            Paper p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });

        AuthorInput first = new AuthorInput();
        first.setName("First Author");
        first.setEmail("first@test.com");

        AuthorInput second = new AuthorInput();
        second.setName("Second Author");
        second.setEmail("second@test.com");

        SubmitPaperRequest request = new SubmitPaperRequest();
        request.setTitle("Default Correspondant Test");
        request.setAbstractText("Abstract");
        request.setAuthors(new ArrayList<>(List.of(first, second)));
        request.setSubThemeIds(List.of(1L));

        paperService.submit("first@test.com", TRACK_ID, request);

        verify(paperRepository).save(argThat(paper ->
                paper.getAuthors().get(0).isCorrespondant()
                        && !paper.getAuthors().get(1).isCorrespondant()));
    }

    // --- RF-12 / RF-13: decide ---

    @Test
    void decide_shouldFail_whenDeciderIsAuthorOfPaper() {
        Long deciderId = 20L;
        User decider = new User();
        decider.setId(deciderId);

        PaperAuthor author = new PaperAuthor();
        author.setUser(decider);

        Paper paper = buildPaperForDecide(deciderId);
        paper.getAuthors().add(author);

        when(paperRepository.findById(paper.getId())).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(deciderId, Role.ORGANISER, ScopeType.ORGANISATION, 3L))
                .thenReturn(true);

        assertThatThrownBy(() -> paperService.decide(deciderId, paper.getId(), PaperStatus.ACCEPTED, null))
                .isInstanceOf(ConflictOfInterestException.class)
                .hasMessageContaining("author of this paper");

        verify(paperRepository, never()).save(any());
        verify(notificationService, never()).notifyPaperDecision(any());
    }

    @Test
    void decide_shouldFail_whenNoReviewSubmittedYet() {
        Long deciderId = 21L;
        Paper paper = buildPaperForDecide(deciderId);

        when(paperRepository.findById(paper.getId())).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(deciderId, Role.ORGANISER, ScopeType.ORGANISATION, 3L))
                .thenReturn(true);
        when(reviewAssignmentRepository.existsByPaperIdAndStatus(paper.getId(), AssignmentStatus.SUBMITTED))
                .thenReturn(false);

        assertThatThrownBy(() -> paperService.decide(deciderId, paper.getId(), PaperStatus.ACCEPTED, null))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("At least one review");

        verify(paperRepository, never()).save(any());
        verify(notificationService, never()).notifyPaperDecision(any());
    }

    @Test
    void decide_shouldSucceed_andCallNotificationService() {
        Long deciderId = 22L;
        Paper paper = buildPaperForDecide(deciderId);

        PaperAuthor correspondant = new PaperAuthor();
        correspondant.setName("Author");
        correspondant.setEmail("author@example.com");
        correspondant.setCorrespondant(true);
        paper.getAuthors().add(correspondant);

        when(paperRepository.findById(paper.getId())).thenReturn(Optional.of(paper));
        when(authorizationService.hasActiveRole(deciderId, Role.ORGANISER, ScopeType.ORGANISATION, 3L))
                .thenReturn(true);
        when(reviewAssignmentRepository.existsByPaperIdAndStatus(paper.getId(), AssignmentStatus.SUBMITTED))
                .thenReturn(true);
        when(paperRepository.save(any(Paper.class))).thenAnswer(inv -> inv.getArgument(0));

        PaperResponse response = paperService.decide(deciderId, paper.getId(), PaperStatus.ACCEPTED, "Well done");

        assertThat(response.getStatus()).isEqualTo(PaperStatus.ACCEPTED);
        assertThat(response.getDecisionMessage()).isEqualTo("Well done");
        verify(notificationService).notifyPaperDecision(any(Paper.class));
    }

    private Paper buildPaperForDecide(Long deciderId) {
        Organisation org = new Organisation();
        org.setId(3L);

        Conference conference = new Conference();
        conference.setId(CONF_ID);
        conference.setOrganisation(org);

        Track t = new Track();
        t.setId(TRACK_ID);
        t.setConference(conference);

        Paper paper = new Paper();
        paper.setId(77L);
        paper.setTitle("Decision Test Paper");
        paper.setAbstractText("Abstract");
        paper.setTrack(t);
        paper.setStatus(PaperStatus.UNDER_REVIEW);
        return paper;
    }

    private SubmitPaperRequest buildRequest(String authorEmail, List<Long> subThemeIds) {
        AuthorInput author = new AuthorInput();
        author.setName("Author Name");
        author.setEmail(authorEmail);

        SubmitPaperRequest request = new SubmitPaperRequest();
        request.setTitle("Test Paper");
        request.setAbstractText("An abstract");
        request.setAuthors(new ArrayList<>(List.of(author)));
        request.setSubThemeIds(subThemeIds);
        return request;
    }
}
