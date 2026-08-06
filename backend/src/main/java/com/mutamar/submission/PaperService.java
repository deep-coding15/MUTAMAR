package com.mutamar.submission;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.SubTheme;
import com.mutamar.conference.SubThemeRepository;
import com.mutamar.conference.Track;
import com.mutamar.conference.TrackRepository;
import com.mutamar.conference.TrackService;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.UserRepository;
import com.mutamar.submission.dto.AuthorInput;
import com.mutamar.submission.dto.PaperResponse;
import com.mutamar.submission.dto.SubmitPaperRequest;
import com.mutamar.submission.exception.CfpClosedException;
import com.mutamar.submission.exception.ConflictOfInterestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaperService {

    private final PaperRepository paperRepository;
    private final TrackService trackService;
    private final TrackRepository trackRepository;
    private final SubThemeRepository subThemeRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;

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
        for (AuthorInput input : request.getAuthors()) {
            // Co-authors without an account cannot be verified for COI — we skip them
            userRepository.findByEmail(input.getEmail()).ifPresent(user -> {
                if (authorizationService.isConferenceOrganiserOrChair(user.getId(), conferenceId)) {
                    throw new ConflictOfInterestException(
                            "Author '" + input.getEmail() + "' is organiser or chair of this conference and cannot submit a paper");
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
}
