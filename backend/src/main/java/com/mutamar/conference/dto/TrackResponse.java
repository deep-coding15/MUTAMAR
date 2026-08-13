package com.mutamar.conference.dto;

import com.mutamar.conference.BlindMode;
import com.mutamar.conference.Track;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
public class TrackResponse {

    private final Long id;
    private final String name;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;
    private final LocalTime heureDebut;
    private final LocalTime heureFin;
    private final Long conferenceId;
    private final LocalDateTime cfpOpenDate;
    private final LocalDateTime cfpCloseDate;
    private final BlindMode blindMode;

    private TrackResponse(Long id, String name, LocalDate dateDebut, LocalDate dateFin,
                          LocalTime heureDebut, LocalTime heureFin, Long conferenceId,
                          LocalDateTime cfpOpenDate, LocalDateTime cfpCloseDate,
                          BlindMode blindMode) {
        this.id = id;
        this.name = name;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
        this.conferenceId = conferenceId;
        this.cfpOpenDate = cfpOpenDate;
        this.cfpCloseDate = cfpCloseDate;
        this.blindMode = blindMode;
    }

    public static TrackResponse from(Track t) {
        return new TrackResponse(
                t.getId(), t.getName(),
                t.getDateDebut(), t.getDateFin(),
                t.getHeureDebut(), t.getHeureFin(),
                t.getConference().getId(),
                t.getCfpOpenDate(), t.getCfpCloseDate(),
                t.getBlindMode()
        );
    }
}
