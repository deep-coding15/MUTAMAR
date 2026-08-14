package com.mutamar.conference;

import com.mutamar.conference.dto.ConfigureBlindModeRequest;
import com.mutamar.conference.dto.ConfigureCfpRequest;
import com.mutamar.conference.dto.CreateTrackRequest;
import com.mutamar.conference.dto.InviteReviewerRequest;
import com.mutamar.conference.dto.TrackResponse;
import com.mutamar.identity.User;
import com.mutamar.identity.UserRoleAssignmentResponse;
import com.mutamar.identity.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TrackController {

    private final TrackService trackService;
    private final UserService userService;

    @PostMapping("/api/conferences/{confId}/tracks")
    @ResponseStatus(HttpStatus.CREATED)
    public TrackResponse create(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long confId,
                                @Valid @RequestBody CreateTrackRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return trackService.create(current.getId(), confId, request);
    }

    @GetMapping("/api/conferences/{confId}/tracks")
    public List<TrackResponse> list(@AuthenticationPrincipal UserDetails userDetails,
                                    @PathVariable Long confId) {
        User current = userService.getByEmail(userDetails.getUsername());
        return trackService.listByConference(current.getId(), confId);
    }

    @PutMapping("/api/tracks/{trackId}/cfp")
    public TrackResponse configureCfp(@AuthenticationPrincipal UserDetails userDetails,
                                      @PathVariable Long trackId,
                                      @Valid @RequestBody ConfigureCfpRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return trackService.configureCfp(current.getId(), trackId, request);
    }

    @GetMapping("/api/tracks/{trackId}/cfp-status")
    public boolean cfpStatus(@PathVariable Long trackId) {
        return trackService.isCfpOpen(trackId);
    }

    @PutMapping("/api/tracks/{trackId}/blind-mode")
    public TrackResponse configureBlindMode(@AuthenticationPrincipal UserDetails userDetails,
                                            @PathVariable Long trackId,
                                            @Valid @RequestBody ConfigureBlindModeRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return trackService.configureBlindMode(current.getId(), trackId, request.getMode());
    }

    @PostMapping("/api/tracks/{trackId}/reviewers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserRoleAssignmentResponse inviteReviewer(@AuthenticationPrincipal UserDetails userDetails,
                               @PathVariable Long trackId,
                               @Valid @RequestBody InviteReviewerRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return UserRoleAssignmentResponse.from(trackService.addReviewerToPool(current.getId(), trackId, request.getUserId()));
    }
}
