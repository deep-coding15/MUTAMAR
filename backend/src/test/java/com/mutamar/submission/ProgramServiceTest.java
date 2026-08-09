package com.mutamar.submission;

import com.mutamar.conference.Conference;
import com.mutamar.conference.ConferenceRepository;
import com.mutamar.conference.Organisation;
import com.mutamar.conference.Track;
import com.mutamar.submission.dto.ConferenceProgramResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgramServiceTest {

    @Mock private ConferenceRepository conferenceRepository;
    @Mock private PaperRepository paperRepository;

    @InjectMocks
    private ProgramService programService;

    @Test
    void getProgram_shouldOnlyIncludeAcceptedPapers() {
        Conference conference = buildConference(1L, "ICAI 2027");
        Track track = buildTrack(10L, "AI Track", conference);
        conference.getTracks().add(track);

        Paper accepted = buildPaper(1L, "Accepted Paper", PaperStatus.ACCEPTED, track);
        buildPaper(2L, "Submitted Paper", PaperStatus.SUBMITTED, track);

        when(conferenceRepository.findById(1L)).thenReturn(Optional.of(conference));
        when(paperRepository.findByTrackConferenceIdAndStatus(1L, PaperStatus.ACCEPTED))
                .thenReturn(List.of(accepted));

        ConferenceProgramResponse response = programService.getProgram(1L);

        assertThat(response.tracks()).hasSize(1);
        assertThat(response.tracks().get(0).papers()).hasSize(1);
        assertThat(response.tracks().get(0).papers().get(0).title()).isEqualTo("Accepted Paper");
    }

    @Test
    void getProgram_shouldReturnAuthorsOrderedByOrderAuthor() {
        Conference conference = buildConference(2L, "CONF 2027");
        Track track = buildTrack(20L, "Track A", conference);
        conference.getTracks().add(track);

        Paper paper = buildPaper(3L, "Multi-author Paper", PaperStatus.ACCEPTED, track);
        paper.getAuthors().add(buildAuthor("Second Author", "Univ B", 2));
        paper.getAuthors().add(buildAuthor("First Author",  "Univ A", 1));
        paper.getAuthors().add(buildAuthor("Third Author",  "Univ C", 3));

        when(conferenceRepository.findById(2L)).thenReturn(Optional.of(conference));
        when(paperRepository.findByTrackConferenceIdAndStatus(2L, PaperStatus.ACCEPTED))
                .thenReturn(List.of(paper));

        ConferenceProgramResponse response = programService.getProgram(2L);

        List<String> authorNames = response.tracks().get(0).papers().get(0).authors()
                .stream().map(a -> a.name()).toList();
        assertThat(authorNames).containsExactly("First Author", "Second Author", "Third Author");
    }

    @Test
    void getProgram_shouldReturnEmptyPaperLists_whenNoAcceptedPapers() {
        Conference conference = buildConference(3L, "Empty Conf");
        Track track = buildTrack(30L, "Track Z", conference);
        conference.getTracks().add(track);

        when(conferenceRepository.findById(3L)).thenReturn(Optional.of(conference));
        when(paperRepository.findByTrackConferenceIdAndStatus(3L, PaperStatus.ACCEPTED))
                .thenReturn(List.of());

        ConferenceProgramResponse response = programService.getProgram(3L);

        assertThat(response.conferenceId()).isEqualTo(3L);
        assertThat(response.tracks()).hasSize(1);
        assertThat(response.tracks().get(0).papers()).isEmpty();
    }

    // ---- helpers ----

    private Conference buildConference(Long id, String title) {
        Organisation org = new Organisation();
        org.setId(99L);
        Conference c = new Conference();
        c.setId(id);
        c.setTitle(title);
        c.setOrganisation(org);
        return c;
    }

    private Track buildTrack(Long id, String name, Conference conference) {
        Track t = new Track();
        t.setId(id);
        t.setName(name);
        t.setConference(conference);
        return t;
    }

    private Paper buildPaper(Long id, String title, PaperStatus status, Track track) {
        Paper p = new Paper();
        p.setId(id);
        p.setTitle(title);
        p.setAbstractText("Abstract of " + title);
        p.setStatus(status);
        p.setTrack(track);
        return p;
    }

    private PaperAuthor buildAuthor(String name, String affiliation, int order) {
        PaperAuthor a = new PaperAuthor();
        a.setName(name);
        a.setAffiliationName(affiliation);
        a.setOrderAuthor(order);
        return a;
    }
}
