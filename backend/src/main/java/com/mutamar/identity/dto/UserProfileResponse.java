package com.mutamar.identity.dto;

import com.mutamar.identity.User;
import lombok.Getter;

@Getter
public class UserProfileResponse {

    private final Long id;
    private final String name;
    private final String email;
    private final String username;
    private final String openAlexId;
    private final String status;

    private UserProfileResponse(Long id, String name, String email,
                                String username, String openAlexId, String status) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.username = username;
        this.openAlexId = openAlexId;
        this.status = status;
    }

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getUsername(),
                user.getOpenAlexId(),
                user.getStatus().name()
        );
    }
}
