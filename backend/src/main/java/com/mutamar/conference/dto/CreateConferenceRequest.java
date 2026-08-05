package com.mutamar.conference.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class CreateConferenceRequest {

    @NotBlank
    private String title;

    private String tagline;

    @NotNull
    private LocalDate dateDebut;

    @NotNull
    private LocalDate dateFin;

    @NotNull
    private LocalTime heureDebut;

    @NotNull
    private LocalTime heureFin;
}
