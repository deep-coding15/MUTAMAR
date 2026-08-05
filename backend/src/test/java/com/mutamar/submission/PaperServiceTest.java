package com.mutamar.submission;

import com.mutamar.common.exception.ValidationException;
import com.mutamar.conference.SubTheme;
import com.mutamar.conference.SubThemeRepository;
import com.mutamar.conference.Track;
import com.mutamar.conference.TrackRepository;
import com.mutamar.conference.TrackService;
import com.mutamar.identity.User;
import com.mutamar.identity.UserRepository;
import com.mutamar.submission.dto.AuthorInput;
import com.mutamar.submission.dto.SubmitPaperRequest;
import com.mutamar.submission.exception.CfpClosedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

    @InjectMocks
    private PaperService paperService;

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

        track = new Track();
        track.setId(10L);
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
