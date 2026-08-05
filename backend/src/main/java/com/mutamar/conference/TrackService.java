package com.mutamar.conference;

import com.mutamar.conference.dto.ConfigureCfpRequest;
import com.mutamar.conference.dto.CreateTrackRequest;
import com.mutamar.conference.dto.TrackResponse;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.Role;
import com.mutamar.identity.ScopeType;
import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TrackService {

    private final TrackRepository trackRepository;
    private final ConferenceRepository conferenceRepository;
    private final ConferenceService conferenceService;
    private final AuthorizationService authorizationService;

    @Transactional
    public TrackResponse create(Long creatorId, Long confId, CreateTrackRequest request) {
        Conference conference = conferenceRepository.findById(confId)
                .orElseThrow(() -> new ResourceNotFoundException("Conference not found: " + confId));

        Long orgId = conference.getOrganisation().getId();
        boolean isOrganiser = authorizationService.hasActiveRole(creatorId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(creatorId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);

        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to create a track");
        }

        Track track = new Track();
        track.setName(request.getName());
        track.setDateDebut(request.getDateDebut());
        track.setDateFin(request.getDateFin());
        track.setHeureDebut(request.getHeureDebut());
        track.setHeureFin(request.getHeureFin());
        track.setConference(conference);

        return TrackResponse.from(trackRepository.save(track));
    }

    @Transactional
    public TrackResponse configureCfp(Long currentUserId, Long trackId, ConfigureCfpRequest request) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new ResourceNotFoundException("Track not found: " + trackId));

        Conference conference = track.getConference();
        Long confId = conference.getId();
        Long orgId = conference.getOrganisation().getId();

        boolean isOrganiser = authorizationService.hasActiveRole(currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);
        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Must be ORGANISER or CHAIR_CONFERENCE to configure CFP");
        }

        if (!request.getCloseDate().isAfter(request.getOpenDate())) {
            throw new ValidationException("CFP close date must be strictly after open date");
        }

        if (!conferenceService.isReadyToPublish(confId)) {
            throw new ValidationException("Conference must have at least one track before configuring CFP");
        }

        track.setCfpOpenDate(request.getOpenDate());
        track.setCfpCloseDate(request.getCloseDate());
        return TrackResponse.from(trackRepository.save(track));
    }

    @Transactional(readOnly = true)
    public boolean isCfpOpen(Long trackId) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new ResourceNotFoundException("Track not found: " + trackId));
        if (track.getCfpOpenDate() == null || track.getCfpCloseDate() == null) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(track.getCfpOpenDate()) && now.isBefore(track.getCfpCloseDate());
    }

    @Transactional(readOnly = true)
    public List<TrackResponse> listByConference(Long currentUserId, Long confId) {
        Conference conference = conferenceRepository.findById(confId)
                .orElseThrow(() -> new ResourceNotFoundException("Conference not found: " + confId));

        Long orgId = conference.getOrganisation().getId();
        boolean isOrganiser = authorizationService.hasActiveRole(currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId);
        boolean isChair = authorizationService.hasActiveRole(currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);

        if (!isOrganiser && !isChair) {
            throw new ForbiddenException("Access denied to tracks of conference " + confId);
        }

        return trackRepository.findByConferenceId(confId).stream()
                .map(TrackResponse::from)
                .toList();
    }
}
