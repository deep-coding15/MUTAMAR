package com.mutamar.conference;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrackRepository extends JpaRepository<Track, Long> {

    List<Track> findByConferenceId(Long conferenceId);

    boolean existsByConferenceId(Long conferenceId);
}
