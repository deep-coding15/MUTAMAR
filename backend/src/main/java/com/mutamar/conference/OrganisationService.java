package com.mutamar.conference;

import com.mutamar.conference.dto.CreateOrganisationRequest;
import com.mutamar.conference.dto.OrganisationResponse;
import com.mutamar.identity.*;
import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrganisationService {

    private final OrganisationRepository organisationRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final UserService userService;
    private final AuthorizationService authorizationService;

    @Transactional
    public OrganisationResponse create(Long creatorId, CreateOrganisationRequest request) {
        User creator = userService.getById(creatorId);

        Organisation org = new Organisation();
        org.setName(request.getName());
        org.setAbbr(request.getAbbr());
        org = organisationRepository.save(org);

        UserRoleAssignment assignment = new UserRoleAssignment();
        assignment.setUser(creator);
        assignment.setRole(Role.ORGANISER);
        assignment.setScopeType(ScopeType.ORGANISATION);
        assignment.setScopeId(org.getId());
        assignment.setStatus(UserRoleStatus.ACTIVE);
        assignmentRepository.save(assignment);

        return OrganisationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public OrganisationResponse getById(Long currentUserId, Long orgId) {
        if (!authorizationService.hasActiveRole(currentUserId, Role.ORGANISER, ScopeType.ORGANISATION, orgId)) {
            throw new ForbiddenException("Access denied to organisation " + orgId);
        }
        Organisation org = organisationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found: " + orgId));
        return OrganisationResponse.from(org);
    }
}
