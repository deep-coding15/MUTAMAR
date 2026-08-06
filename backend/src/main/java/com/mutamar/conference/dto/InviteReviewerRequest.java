package com.mutamar.conference.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InviteReviewerRequest {

    @NotNull
    private Long userId;
}
