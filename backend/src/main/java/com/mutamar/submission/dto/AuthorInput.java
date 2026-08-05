package com.mutamar.submission.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuthorInput {

    @NotBlank
    private String name;

    @NotBlank
    @Email
    private String email;

    private String affiliationName;

    private Boolean isCorrespondant;
}
