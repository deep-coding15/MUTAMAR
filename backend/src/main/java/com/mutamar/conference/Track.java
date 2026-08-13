package com.mutamar.conference;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tracks")
@Getter
@Setter
public class Track {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private LocalDate dateDebut;
    private LocalDate dateFin;

    private LocalTime heureDebut;
    private LocalTime heureFin;

    private LocalDateTime cfpOpenDate;
    private LocalDateTime cfpCloseDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BlindMode blindMode = BlindMode.SIMPLE;

    @ManyToOne(optional = false)
    @JoinColumn(name = "conference_id", nullable = false)
    private Conference conference;

    @ManyToMany
    @JoinTable(
        name = "track_sub_themes",
        joinColumns = @JoinColumn(name = "track_id"),
        inverseJoinColumns = @JoinColumn(name = "sub_theme_id")
    )
    private List<SubTheme> subThemes = new ArrayList<>();
}
