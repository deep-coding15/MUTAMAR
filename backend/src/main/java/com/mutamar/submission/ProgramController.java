package com.mutamar.submission;

import com.mutamar.submission.dto.ConferenceProgramResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProgramController {

    private final ProgramService programService;

    @GetMapping("/api/conferences/{conferenceId}/program")
    public ConferenceProgramResponse getProgram(@PathVariable Long conferenceId) {
        return programService.getProgram(conferenceId);
    }
}
