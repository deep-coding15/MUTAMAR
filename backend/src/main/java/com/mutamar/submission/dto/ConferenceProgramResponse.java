package com.mutamar.submission.dto;

import java.util.List;

public record ConferenceProgramResponse(
        Long conferenceId,
        String conferenceTitle,
        List<TrackProgramResponse> tracks
) {}
