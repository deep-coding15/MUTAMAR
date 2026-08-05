package com.mutamar.conference.dto;

import com.mutamar.conference.Conference;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
public class ConferenceResponse {

    private final Long id;
    private final String title;
    private final String tagline;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;
    private final LocalTime heureDebut;
    private final LocalTime heureFin;
    private final LocalDateTime createdAt;
    private final Long organisationId;

    private ConferenceResponse(Long id, String title, String tagline,
                               LocalDate dateDebut, LocalDate dateFin,
                               LocalTime heureDebut, LocalTime heureFin,
                               LocalDateTime createdAt, Long organisationId) {
        this.id = id;
        this.title = title;
        this.tagline = tagline;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
        this.createdAt = createdAt;
        this.organisationId = organisationId;
    }

    public static ConferenceResponse from(Conference c) {
        return new ConferenceResponse(
                c.getId(), c.getTitle(), c.getTagline(),
                c.getDateDebut(), c.getDateFin(),
                c.getHeureDebut(), c.getHeureFin(),
                c.getCreatedAt(),
                c.getOrganisation().getId()
        );
    }
}
