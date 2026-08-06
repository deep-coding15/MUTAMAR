package com.mutamar.review.dto;

import com.mutamar.identity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssignReviewerRequest {

    @NotNull
    private Role role;
}
