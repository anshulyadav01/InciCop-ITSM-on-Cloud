package com.incicop.incident.service;

import com.incicop.incident.dto.CreateIncidentRequest;
import com.incicop.incident.dto.IncidentDetailResponse;
import com.incicop.incident.dto.ResolveIncidentRequest;
import com.incicop.incident.dto.UpdateStatusRequest;
import com.incicop.incident.entity.Incident;
import com.incicop.incident.entity.IncidentActivity;
import com.incicop.incident.entity.IncidentComment;
import com.incicop.incident.entity.IncidentStatus;
import com.incicop.incident.entity.Priority;
import com.incicop.incident.entity.Role;
import com.incicop.incident.event.IncidentEventPublisher;
import com.incicop.incident.exception.BadRequestException;
import com.incicop.incident.exception.ConflictException;
import com.incicop.incident.exception.ForbiddenException;
import com.incicop.incident.repository.IncidentActivityRepository;
import com.incicop.incident.repository.IncidentCommentRepository;
import com.incicop.incident.repository.IncidentRepository;
import com.incicop.incident.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentServiceUnitTest {

    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private IncidentCommentRepository commentRepository;
    @Mock
    private IncidentActivityRepository activityRepository;
    @Mock
    private IncidentEventPublisher eventPublisher;

    private IncidentService incidentService;

    private final AuthenticatedUser reporter = new AuthenticatedUser(1L, "user@incicop.io", "Alice Reporter", Role.USER);
    private final AuthenticatedUser engineer = new AuthenticatedUser(2L, "eng@incicop.io", "Bob Engineer", Role.ENGINEER);
    private final AuthenticatedUser otherEngineer = new AuthenticatedUser(3L, "eng2@incicop.io", "Carl Engineer", Role.ENGINEER);

    @BeforeEach
    void setUp() {
        incidentService = new IncidentService(incidentRepository, commentRepository, activityRepository, eventPublisher);
    }

    @Test
    void createIncidentRejectsNonUserRoles() {
        CreateIncidentRequest req = new CreateIncidentRequest("DB down", "Cannot connect to primary", Priority.CRITICAL, "Happened 2m ago");
        assertThatThrownBy(() -> incidentService.createIncident(req, engineer))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createIncidentStartsOpenAndUnassignedWithInitialComment() {
        CreateIncidentRequest req = new CreateIncidentRequest("DB down", "Cannot connect to primary", Priority.CRITICAL, "Initial trace attached");

        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> {
            Incident i = inv.getArgument(0);
            i.setId(100L);
            return i;
        });
        when(commentRepository.save(any(IncidentComment.class))).thenAnswer(inv -> {
            IncidentComment c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });
        when(activityRepository.save(any(IncidentActivity.class))).thenAnswer(inv -> {
            IncidentActivity a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        IncidentDetailResponse detail = incidentService.createIncident(req, reporter);

        assertThat(detail.incident().status()).isEqualTo(IncidentStatus.OPEN);
        assertThat(detail.incident().assignedEngineerId()).isNull();
        assertThat(detail.incident().createdByUserId()).isEqualTo(1L);
        assertThat(detail.comments()).hasSize(1);
        assertThat(detail.activities()).hasSize(1);
    }

    @Test
    void concurrentPickupConflictThrowsConflictException() {
        when(incidentRepository.claimUnassignedIncident(
                eq(50L), eq(2L), eq("Bob Engineer"), eq(IncidentStatus.OPEN), eq(IncidentStatus.ASSIGNED), any(Instant.class)
        )).thenReturn(0);
        when(incidentRepository.existsById(50L)).thenReturn(true);

        assertThatThrownBy(() -> incidentService.pickUpIncident(50L, engineer))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void invalidTransitionOpenToResolvedIsRejected() {
        Incident openIncident = buildIncident(5L, IncidentStatus.OPEN, 1L, 2L);
        when(incidentRepository.findById(5L)).thenReturn(Optional.of(openIncident));

        assertThatThrownBy(() -> incidentService.updateStatus(5L, new UpdateStatusRequest(IncidentStatus.RESOLVED, "Done"), engineer))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void resolveRequiresNonBlankResolutionComment() {
        Incident inProgress = buildIncident(6L, IncidentStatus.IN_PROGRESS, 1L, 2L);
        when(incidentRepository.findById(6L)).thenReturn(Optional.of(inProgress));

        assertThatThrownBy(() -> incidentService.resolveIncident(6L, new ResolveIncidentRequest("   "), engineer))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void unassignedEngineerCannotChangeStatus() {
        Incident assignedToBob = buildIncident(7L, IncidentStatus.ASSIGNED, 1L, 2L);
        when(incidentRepository.findById(7L)).thenReturn(Optional.of(assignedToBob));

        assertThatThrownBy(() -> incidentService.updateStatus(7L, new UpdateStatusRequest(IncidentStatus.IN_PROGRESS, null), otherEngineer))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void validResolvePublishesEventAndSetsResolvedTimestamp() {
        Incident inProgress = buildIncident(8L, IncidentStatus.IN_PROGRESS, 1L, 2L);
        when(incidentRepository.findById(8L)).thenReturn(Optional.of(inProgress));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));
        when(commentRepository.save(any(IncidentComment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(activityRepository.save(any(IncidentActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        IncidentDetailResponse detail = incidentService.resolveIncident(8L, new ResolveIncidentRequest("Fixed connection pool leak"), engineer);

        assertThat(detail.incident().status()).isEqualTo(IncidentStatus.RESOLVED);
        assertThat(detail.incident().resolvedAt()).isNotNull();
        verify(eventPublisher).publishIncidentResolved(any());
    }

    private Incident buildIncident(Long id, IncidentStatus status, Long reporterId, Long engineerId) {
        Incident incident = new Incident();
        incident.setId(id);
        incident.setTitle("Test incident");
        incident.setDescription("Detailed description");
        incident.setPriority(Priority.HIGH);
        incident.setStatus(status);
        incident.setCreatedByUserId(reporterId);
        incident.setCreatedByName("Alice Reporter");
        incident.setAssignedEngineerId(engineerId);
        incident.setAssignedEngineerName(engineerId != null ? "Bob Engineer" : null);
        return incident;
    }
}
