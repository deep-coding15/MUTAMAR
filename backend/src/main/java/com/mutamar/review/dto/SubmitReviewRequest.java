package com.mutamar.review.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubmitReviewRequest {

    @NotNull
    private Integer score;

    private String comment;
}
