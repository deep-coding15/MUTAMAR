package com.mutamar.submission;

import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.conference.ConferenceRepository;
import com.mutamar.submission.dto.ConferenceProgramResponse;
import com.mutamar.submission.dto.ProgramAuthorResponse;
import com.mutamar.submission.dto.ProgramPaperResponse;
import com.mutamar.submission.dto.TrackProgramResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProgramService {

    private final ConferenceRepository conferenceRepository;
    private final PaperRepository paperRepository;

    @Transactional(readOnly = true)
    public ConferenceProgramResponse getProgram(Long conferenceId) {
        var conference = conferenceRepository.findById(conferenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Conference not found: " + conferenceId));

        List<Paper> acceptedPapers = paperRepository
                .findByTrackConferenceIdAndStatus(conferenceId, PaperStatus.ACCEPTED);

        Map<Long, List<Paper>> byTrack = acceptedPapers.stream()
                .collect(Collectors.groupingBy(p -> p.getTrack().getId()));

        List<TrackProgramResponse> trackResponses = conference.getTracks().stream()
                .map(track -> {
                    List<ProgramPaperResponse> paperResponses = byTrack
                            .getOrDefault(track.getId(), List.of())
                            .stream()
                            .map(paper -> {
                                List<ProgramAuthorResponse> authors = paper.getAuthors().stream()
                                        .sorted(Comparator.comparingInt(PaperAuthor::getOrderAuthor))
                                        .map(a -> new ProgramAuthorResponse(a.getName(), a.getAffiliationName()))
                                        .toList();
                                return new ProgramPaperResponse(
                                        paper.getId(), paper.getTitle(), paper.getAbstractText(), authors);
                            })
                            .toList();
                    return new TrackProgramResponse(track.getId(), track.getName(), paperResponses);
                })
                .toList();

        return new ConferenceProgramResponse(conference.getId(), conference.getTitle(), trackResponses);
    }
}
