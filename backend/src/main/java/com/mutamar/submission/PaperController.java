package com.mutamar.submission;

import com.mutamar.identity.User;
import com.mutamar.identity.UserService;
import com.mutamar.submission.dto.DecidePaperRequest;
import com.mutamar.submission.dto.PaperResponse;
import com.mutamar.submission.dto.SubmitPaperRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class PaperController {

    private final PaperService paperService;
    private final UserService userService;

    @PostMapping("/api/tracks/{trackId}/papers")
    @ResponseStatus(HttpStatus.CREATED)
    public PaperResponse submit(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long trackId,
                                @Valid @RequestBody SubmitPaperRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return paperService.submit(current.getEmail(), trackId, request);
    }

    @GetMapping("/api/papers/{paperId}")
    public PaperResponse getPaper(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long paperId) {
        User current = userService.getByEmail(userDetails.getUsername());
        return paperService.getPaper(current.getId(), paperId);
    }

    @PostMapping("/api/papers/{paperId}/decision")
    public PaperResponse decide(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long paperId,
                                @RequestBody DecidePaperRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return paperService.decide(current.getId(), paperId, request.getDecision(), request.getMessage());
    }
}
