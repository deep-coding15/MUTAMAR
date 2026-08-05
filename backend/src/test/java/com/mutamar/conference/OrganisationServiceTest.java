package com.mutamar.conference;

import com.mutamar.conference.dto.CreateOrganisationRequest;
import com.mutamar.identity.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganisationServiceTest {

    @Mock private OrganisationRepository organisationRepository;
    @Mock private UserRoleAssignmentRepository assignmentRepository;
    @Mock private UserService userService;
    @Mock private AuthorizationService authorizationService;

    @InjectMocks
    private OrganisationService organisationService;

    @Test
    void create_shouldAssignOrganiserRole_toCreator() {
        User creator = new User();
        creator.setId(1L);

        Organisation savedOrg = new Organisation();
        savedOrg.setId(10L);
        savedOrg.setName("ACME Research");

        when(userService.getById(1L)).thenReturn(creator);
        when(organisationRepository.save(any(Organisation.class))).thenReturn(savedOrg);

        CreateOrganisationRequest request = new CreateOrganisationRequest();
        request.setName("ACME Research");

        organisationService.create(1L, request);

        ArgumentCaptor<UserRoleAssignment> captor = ArgumentCaptor.forClass(UserRoleAssignment.class);
        verify(assignmentRepository).save(captor.capture());

        UserRoleAssignment assignment = captor.getValue();
        assertThat(assignment.getRole()).isEqualTo(Role.ORGANISER);
        assertThat(assignment.getScopeType()).isEqualTo(ScopeType.ORGANISATION);
        assertThat(assignment.getScopeId()).isEqualTo(10L);
        assertThat(assignment.getStatus()).isEqualTo(UserRoleStatus.ACTIVE);
        assertThat(assignment.getUser()).isEqualTo(creator);
    }
}
