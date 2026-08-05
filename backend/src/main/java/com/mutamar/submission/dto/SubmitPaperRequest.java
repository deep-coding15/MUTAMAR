package com.mutamar.submission.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class SubmitPaperRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String abstractText;

    @NotEmpty
    @Valid
    private List<AuthorInput> authors;

    @NotEmpty
    private List<Long> subThemeIds;
}
