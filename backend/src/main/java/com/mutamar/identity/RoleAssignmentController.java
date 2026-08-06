package com.mutamar.identity;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/role-assignments")
@RequiredArgsConstructor
public class RoleAssignmentController {

    private final UserRoleAssignmentService userRoleAssignmentService;
    private final UserService userService;

    @PostMapping("/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long id) {
        User current = userService.getByEmail(userDetails.getUsername());
        userRoleAssignmentService.acceptReviewerInvitation(current.getId(), id);
    }

    @PostMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long id) {
        User current = userService.getByEmail(userDetails.getUsername());
        userRoleAssignmentService.declineReviewerInvitation(current.getId(), id);
    }
}
