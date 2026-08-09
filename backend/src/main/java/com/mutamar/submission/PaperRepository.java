package com.mutamar.submission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaperRepository extends JpaRepository<Paper, Long> {

    List<Paper> findByTrackConferenceIdAndStatus(Long conferenceId, PaperStatus status);
}
