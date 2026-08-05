package com.mutamar.conference;

import com.mutamar.conference.dto.CreateOrganisationRequest;
import com.mutamar.conference.dto.OrganisationResponse;
import com.mutamar.identity.User;
import com.mutamar.identity.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organisations")
@RequiredArgsConstructor
public class OrganisationController {

    private final OrganisationService organisationService;
    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganisationResponse create(@AuthenticationPrincipal UserDetails userDetails,
                                       @Valid @RequestBody CreateOrganisationRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        return organisationService.create(current.getId(), request);
    }

    @GetMapping("/{id}")
    public OrganisationResponse getById(@AuthenticationPrincipal UserDetails userDetails,
                                        @PathVariable Long id) {
        User current = userService.getByEmail(userDetails.getUsername());
        return organisationService.getById(current.getId(), id);
    }
}
