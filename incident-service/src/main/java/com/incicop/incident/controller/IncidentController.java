package com.incicop.incident.controller;

import com.incicop.incident.dto.ActivityResponse;
import com.incicop.incident.dto.AddCommentRequest;
import com.incicop.incident.dto.AssignIncidentRequest;
import com.incicop.incident.dto.CommentResponse;
import com.incicop.incident.dto.CreateIncidentRequest;
import com.incicop.incident.dto.IncidentDetailResponse;
import com.incicop.incident.dto.IncidentResponse;
import com.incicop.incident.dto.IncidentStatsResponse;
import com.incicop.incident.dto.PagedResponse;
import com.incicop.incident.dto.ResolveIncidentRequest;
import com.incicop.incident.dto.UpdateStatusRequest;
import com.incicop.incident.entity.IncidentStatus;
import com.incicop.incident.entity.Priority;
import com.incicop.incident.security.AuthenticatedUser;
import com.incicop.incident.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping
    public ResponseEntity<IncidentDetailResponse> createIncident(
            @Valid @RequestBody CreateIncidentRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.createIncident(request, principal));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<IncidentResponse>> listIncidents(
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.listIncidents(scope, status, priority, page, size, principal));
    }

    @GetMapping("/stats")
    public ResponseEntity<IncidentStatsResponse> getStats(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(incidentService.getStats(principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentDetailResponse> getIncidentDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.getIncidentDetails(id, principal));
    }

    @PostMapping("/{id}/pickup")
    public ResponseEntity<IncidentDetailResponse> pickUpIncident(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.pickUpIncident(id, principal));
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<IncidentDetailResponse> assignIncident(
            @PathVariable Long id,
            @Valid @RequestBody AssignIncidentRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.assignIncident(id, request, principal));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<IncidentDetailResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.updateStatus(id, request, principal));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<IncidentDetailResponse> resolveIncident(
            @PathVariable Long id,
            @Valid @RequestBody ResolveIncidentRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.resolveIncident(id, request, principal));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable Long id,
            @Valid @RequestBody AddCommentRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.addComment(id, request, principal));
    }

    @GetMapping("/{id}/comments")
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.getComments(id, principal));
    }

    @GetMapping("/{id}/activities")
    public ResponseEntity<List<ActivityResponse>> getActivities(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(incidentService.getActivities(id, principal));
    }
}
