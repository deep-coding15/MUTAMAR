package com.mutamar.submission.dto;

import java.util.List;

public record TrackProgramResponse(
        Long trackId,
        String trackName,
        List<ProgramPaperResponse> papers
) {}
