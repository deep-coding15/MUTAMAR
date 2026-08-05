package com.mutamar.conference.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrganisationRequest {

    @NotBlank
    private String name;

    private String abbr;
}
