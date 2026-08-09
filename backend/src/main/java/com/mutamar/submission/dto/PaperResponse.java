package com.mutamar.submission.dto;

import com.mutamar.submission.Paper;
import com.mutamar.submission.PaperAuthor;
import com.mutamar.submission.PaperStatus;
import lombok.Getter;

import java.util.List;

@Getter
public class PaperResponse {

    private final Long id;
    private final String title;
    private final String abstractText;
    private final String fileUrl;
    private final String doiId;
    private final PaperStatus status;
    private final String decisionMessage;
    private final Long trackId;
    private final List<Long> subThemeIds;
    private final List<AuthorSummary> authors;

    private PaperResponse(Long id, String title, String abstractText, String fileUrl,
                          String doiId, PaperStatus status, String decisionMessage,
                          Long trackId, List<Long> subThemeIds, List<AuthorSummary> authors) {
        this.id = id;
        this.title = title;
        this.abstractText = abstractText;
        this.fileUrl = fileUrl;
        this.doiId = doiId;
        this.status = status;
        this.decisionMessage = decisionMessage;
        this.trackId = trackId;
        this.subThemeIds = subThemeIds;
        this.authors = authors;
    }

    public static PaperResponse from(Paper paper) {
        List<Long> subThemeIds = paper.getSubThemes().stream()
                .map(st -> st.getId())
                .toList();
        List<AuthorSummary> authors = paper.getAuthors().stream()
                .map(AuthorSummary::from)
                .toList();
        return new PaperResponse(
                paper.getId(), paper.getTitle(), paper.getAbstractText(),
                paper.getFileUrl(), paper.getDoiId(), paper.getStatus(),
                paper.getDecisionMessage(),
                paper.getTrack().getId(), subThemeIds, authors
        );
    }

    public record AuthorSummary(Long id, String name, String email,
                                String affiliationName, boolean isCorrespondant,
                                int orderAuthor, Long userId) {
        public static AuthorSummary from(PaperAuthor pa) {
            return new AuthorSummary(
                    pa.getId(), pa.getName(), pa.getEmail(),
                    pa.getAffiliationName(), pa.isCorrespondant(),
                    pa.getOrderAuthor(),
                    pa.getUser() != null ? pa.getUser().getId() : null
            );
        }
    }
}
