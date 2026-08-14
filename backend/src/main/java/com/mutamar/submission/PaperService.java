package com.mutamar.submission;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.BlindMode;
import com.mutamar.conference.SubTheme;
import com.mutamar.conference.SubThemeRepository;
import com.mutamar.conference.Track;
import com.mutamar.conference.TrackRepository;
import com.mutamar.conference.TrackService;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.Role;
import com.mutamar.identity.ScopeType;
import com.mutamar.identity.UserRepository;
import com.mutamar.review.AssignmentStatus;
import com.mutamar.review.ReviewAssignmentRepository;
import com.mutamar.submission.dto.AuthorInput;
import com.mutamar.submission.dto.PaperResponse;
import com.mutamar.submission.dto.SubmitPaperRequest;
import com.mutamar.common.exception.ConflictOfInterestException;
import com.mutamar.conference.exception.CfpClosedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaperService {

    private static final Set<AssignmentStatus> ACTIVE_REVIEWER_STATUSES = Set.of(
            AssignmentStatus.INVITED,
            AssignmentStatus.ASSIGNED,
            AssignmentStatus.COI_FLAGGED,
            AssignmentStatus.SUBMITTED
    );

    private final PaperRepository paperRepository;
    private final TrackService trackService;
    private final TrackRepository trackRepository;
    private final SubThemeRepository subThemeRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final ReviewAssignmentRepository reviewAssignmentRepository;
    private final NotificationService notificationService;

    @Transactional
    public PaperResponse submit(String currentUserEmail, Long trackId, SubmitPaperRequest request) {
        if (!trackService.isCfpOpen(trackId)) {
            throw new CfpClosedException("The call for papers for track " + trackId + " is not open");
        }

        boolean isAmongAuthors = request.getAuthors().stream()
                .anyMatch(a -> a.getEmail().equalsIgnoreCase(currentUserEmail));
        if (!isAmongAuthors) {
            throw new ForbiddenException("Submitting user must be listed as an author");
        }

        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new ResourceNotFoundException("Track not found: " + trackId));

        Long conferenceId = track.getConference().getId();

        // Resolve corresponding author: first explicitly marked, or first in list by default
        AuthorInput correspondantInput = request.getAuthors().stream()
                .filter(a -> Boolean.TRUE.equals(a.getIsCorrespondant()))
                .findFirst()
                .orElse(request.getAuthors().get(0));

        // COI check 1: the authenticated user submitting the paper
        userRepository.findByEmail(currentUserEmail).ifPresent(submitter -> {
            if (authorizationService.isConferenceOrganiserOrChair(submitter.getId(), conferenceId)) {
                throw new ConflictOfInterestException(
                        "You are organiser or chair of this conference and cannot submit a paper");
            }
        });

        // COI check 2: the corresponding author, only if different from the submitter
        if (!correspondantInput.getEmail().equalsIgnoreCase(currentUserEmail)) {
            userRepository.findByEmail(correspondantInput.getEmail()).ifPresent(correspondant -> {
                if (authorizationService.isConferenceOrganiserOrChair(correspondant.getId(), conferenceId)) {
                    throw new ConflictOfInterestException(
                            "The corresponding author is organiser or chair of this conference and cannot be listed as corresponding author");
                }
            });
        }

        Set<Long> trackSubThemeIds = track.getSubThemes().stream()
                .map(SubTheme::getId)
                .collect(Collectors.toSet());

        List<SubTheme> subThemes = subThemeRepository.findAllById(request.getSubThemeIds());
        if (subThemes.size() != request.getSubThemeIds().size()) {
            throw new ResourceNotFoundException("One or more sub-themes not found");
        }

        for (SubTheme st : subThemes) {
            if (!trackSubThemeIds.contains(st.getId())) {
                throw new ValidationException(
                        "SubTheme " + st.getId() + " does not belong to track " + trackId);
            }
        }

        Paper paper = new Paper();
        paper.setTitle(request.getTitle());
        paper.setAbstractText(request.getAbstractText());
        paper.setTrack(track);
        paper.setStatus(PaperStatus.SUBMITTED);
        paper.setSubmittedAt(LocalDateTime.now());
        paper.setSubThemes(subThemes);

        List<AuthorInput> authorInputs = request.getAuthors();
        for (int i = 0; i < authorInputs.size(); i++) {
            AuthorInput input = authorInputs.get(i);

            PaperAuthor pa = new PaperAuthor();
            pa.setName(input.getName());
            pa.setEmail(input.getEmail());
            pa.setAffiliationName(input.getAffiliationName());
            pa.setOrderAuthor(i + 1);
            pa.setPaper(paper);

            boolean correspondant = (i == 0);
            if (input.getIsCorrespondant() != null) {
                correspondant = input.getIsCorrespondant();
            }
            pa.setCorrespondant(correspondant);

            userRepository.findByEmail(input.getEmail()).ifPresent(pa::setUser);

            paper.getAuthors().add(pa);
        }

        Paper saved = paperRepository.save(paper);
        return PaperResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaperResponse getPaper(Long currentUserId, Long paperId) {
        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("Paper not found: " + paperId));

        Long confId = paper.getTrack().getConference().getId();
        Long orgId = paper.getTrack().getConference().getOrganisation().getId();

        boolean isOrganiser = authorizationService.hasActiveRole(currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);
        boolean isAssignedReviewer = reviewAssignmentRepository
                .existsByPaperIdAndReviewerIdAndStatusIn(paperId, currentUserId, ACTIVE_REVIEWER_STATUSES);
        boolean isAuthor = paper.getAuthors().stream()
                .anyMatch(a -> a.getUser() != null && currentUserId.equals(a.getUser().getId()));

        if (!isOrganiser && !isChair && !isAssignedReviewer && !isAuthor) {
            throw new ForbiddenException("Access denied to paper " + paperId);
        }

        boolean shouldAnonymize = paper.getTrack().getBlindMode() == BlindMode.DOUBLE
                && !isOrganiser && !isChair && !isAuthor;

        return PaperResponse.from(paper, shouldAnonymize);
    }

    @Transactional
    public PaperResponse decide(Long currentUserId, Long paperId, PaperStatus decision, String message) {
        if (decision != PaperStatus.ACCEPTED && decision != PaperStatus.REJECTED) {
            throw new ValidationException("Decision must be ACCEPTED or REJECTED");
        }

        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("Paper not found: " + paperId));

        Long confId = paper.getTrack().getConference().getId();
        Long orgId = paper.getTrack().getConference().getOrganisation().getId();

        boolean isOrganiser = authorizationService.hasActiveRole(
                currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(
                currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);
        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to make a decision");
        }

        boolean isAuthor = paper.getAuthors().stream()
                .anyMatch(a -> a.getUser() != null && currentUserId.equals(a.getUser().getId()));
        if (isAuthor) {
            throw new ConflictOfInterestException(
                    "You are an author of this paper and cannot make a decision on it");
        }

        if (!reviewAssignmentRepository.existsByPaperIdAndStatus(paperId, AssignmentStatus.SUBMITTED)) {
            throw new ValidationException(
                    "At least one review must be submitted before making a decision");
        }

        paper.setStatus(decision);
        paper.setDecisionMessage(message);
        Paper saved = paperRepository.save(paper);

        notificationService.notifyPaperDecision(saved);
        return PaperResponse.from(saved);
    }
}
