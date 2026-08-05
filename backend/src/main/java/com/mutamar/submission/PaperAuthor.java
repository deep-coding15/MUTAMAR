package com.mutamar.submission;

import com.mutamar.identity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "paper_authors")
@Getter
@Setter
public class PaperAuthor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    private String affiliationName;

    private boolean isCorrespondant;

    private int orderAuthor;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;
}
