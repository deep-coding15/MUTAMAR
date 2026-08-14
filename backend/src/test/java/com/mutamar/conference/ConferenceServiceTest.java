package com.mutamar.conference;

import com.mutamar.conference.dto.CreateConferenceRequest;
import com.mutamar.identity.AuthorizationService;
import com.mutamar.identity.Role;
import com.mutamar.identity.ScopeType;
import com.mutamar.identity.UserService;
import com.mutamar.common.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConferenceServiceTest {

    @Mock private ConferenceRepository conferenceRepository;
    @Mock private OrganisationRepository organisationRepository;
    @Mock private TrackRepository trackRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private UserService userService;

    @InjectMocks
    private ConferenceService conferenceService;

    @Test
    void create_shouldThrow_whenUserIsNotOrganiser() {
        Organisation org = new Organisation();
        org.setId(5L);
        when(organisationRepository.findById(5L)).thenReturn(Optional.of(org));
        when(authorizationService.hasActiveRole(1L, Role.ORGANISER, ScopeType.ORGANISATION, 5L))
                .thenReturn(false);

        CreateConferenceRequest request = new CreateConferenceRequest();
        request.setTitle("ICAI 2027");
        request.setDateDebut(LocalDate.of(2027, 6, 1));
        request.setDateFin(LocalDate.of(2027, 6, 3));
        request.setHeureDebut(LocalTime.of(9, 0));
        request.setHeureFin(LocalTime.of(18, 0));

        assertThatThrownBy(() -> conferenceService.create(1L, 5L, request))
                .isInstanceOf(ForbiddenException.class);

        verify(conferenceRepository, never()).save(any());
    }
}
