package com.mutamar.conference;

import com.mutamar.conference.dto.ConferenceResponse;
import com.mutamar.conference.dto.CreateConferenceRequest;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.Role;
import com.mutamar.identity.ScopeType;
import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConferenceService {

    private final ConferenceRepository conferenceRepository;
    private final OrganisationRepository organisationRepository;
    private final TrackRepository trackRepository;
    private final AuthorizationService authorizationService;

    @Transactional
    public ConferenceResponse create(Long creatorId, Long orgId, CreateConferenceRequest request) {
        if (!authorizationService.hasActiveRole(creatorId, Role.ORGANISER, ScopeType.ORGANISATION, orgId)) {
            throw new ForbiddenException("Must be ORGANISER on organisation " + orgId + " to create a conference");
        }

        Organisation org = organisationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found: " + orgId));

        Conference conference = new Conference();
        conference.setTitle(request.getTitle());
        conference.setTagline(request.getTagline());
        conference.setDateDebut(request.getDateDebut());
        conference.setDateFin(request.getDateFin());
        conference.setHeureDebut(request.getHeureDebut());
        conference.setHeureFin(request.getHeureFin());
        conference.setOrganisation(org);

        return ConferenceResponse.from(conferenceRepository.save(conference));
    }

    @Transactional(readOnly = true)
    public ConferenceResponse getById(Long currentUserId, Long confId) {
        Conference conference = conferenceRepository.findById(confId)
                .orElseThrow(() -> new ResourceNotFoundException("Conference not found: " + confId));

        boolean isChair = authorizationService.hasActiveRole(
                currentUserId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, confId);
        boolean isOrganiser = authorizationService.hasActiveRole(
                currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, conference.getOrganisation().getId());

        if (!isChair && !isOrganiser) {
            throw new ForbiddenException("Access denied to conference " + confId);
        }

        return ConferenceResponse.from(conference);
    }

    @Transactional(readOnly = true)
    public boolean isReadyToPublish(Long conferenceId) {
        if (!conferenceRepository.existsById(conferenceId)) {
            throw new ResourceNotFoundException("Conference not found: " + conferenceId);
        }
        return trackRepository.existsByConferenceId(conferenceId);
    }
}
