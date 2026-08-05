package com.mutamar.identity;

import com.mutamar.identity.dto.UpdateProfileRequest;
import com.mutamar.identity.dto.UserProfileResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserProfileResponse getMe(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getByEmail(userDetails.getUsername());
        return UserProfileResponse.from(user);
    }

    @PutMapping("/me")
    public UserProfileResponse updateMe(@AuthenticationPrincipal UserDetails userDetails,
                                        @Valid @RequestBody UpdateProfileRequest request) {
        User current = userService.getByEmail(userDetails.getUsername());
        User updated = userService.updateProfile(current.getId(), request.getName(), request.getEmail());
        return UserProfileResponse.from(updated);
    }
}
