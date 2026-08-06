package com.mutamar.identity;

import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.conference.Conference;
import com.mutamar.conference.ConferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final UserRoleAssignmentRepository assignmentRepository;
    private final ConferenceRepository conferenceRepository;

    public boolean hasActiveRole(Long userId, Role role, ScopeType scopeType, Long scopeId) {
        return assignmentRepository.existsByUserIdAndRoleAndScopeTypeAndScopeIdAndStatus(
                userId, role, scopeType, scopeId, UserRoleStatus.ACTIVE);
    }

    public boolean isConferenceOrganiserOrChair(Long userId, Long conferenceId) {
        Conference conference = conferenceRepository.findById(conferenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Conference not found: " + conferenceId));
        Long orgId = conference.getOrganisation().getId();
        return hasActiveRole(userId, Role.ORGANISER, ScopeType.ORGANISATION, orgId)
                || hasActiveRole(userId, Role.CHAIR_CONFERENCE, ScopeType.CONFERENCE, conferenceId);
    }
}
