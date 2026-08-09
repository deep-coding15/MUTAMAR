package com.mutamar.submission.dto;

import java.util.List;

public record ProgramPaperResponse(
        Long paperId,
        String title,
        String abstractText,
        List<ProgramAuthorResponse> authors
) {}
