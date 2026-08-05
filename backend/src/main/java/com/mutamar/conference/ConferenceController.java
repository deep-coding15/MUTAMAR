package com.mutamar.conference;

import com.mutamar.conference.dto.ConferenceResponse;
import com.mutamar.conference.dto.CreateConferenceRequest;
import com.mutamar.identity.User;
import com.mutamar.identity.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ConferenceController {

    private final ConferenceService conferenceService;
    private final UserService userService;

    @PostMapping("/api/organisations/{orgId}/conferences")
    @ResponseStatus(HttpStatus.CREATED)
    public ConferenceResponse create(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable Long orgId,
                                     @Valid @RequestBody CreateConferenceRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return conferenceService.create(current.getId(), orgId, request);
    }

    @GetMapping("/api/conferences/{id}")
    public ConferenceResponse getById(@AuthenticationPrincipal UserDetails userDetails,
                                      @PathVariable Long id) {
        User current = userService.getByEmail(userDetails.getUsername());
        return conferenceService.getById(current.getId(), id);
    }
}
