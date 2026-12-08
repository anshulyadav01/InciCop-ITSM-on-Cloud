package com.incicop.incident.service;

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
import com.incicop.incident.entity.ActivityType;
import com.incicop.incident.entity.Incident;
import com.incicop.incident.entity.IncidentActivity;
import com.incicop.incident.entity.IncidentComment;
import com.incicop.incident.entity.IncidentStatus;
import com.incicop.incident.entity.Priority;
import com.incicop.incident.entity.Role;
import com.incicop.incident.event.IncidentAssignedEvent;
import com.incicop.incident.event.IncidentEventPublisher;
import com.incicop.incident.event.IncidentResolvedEvent;
import com.incicop.incident.exception.BadRequestException;
import com.incicop.incident.exception.ConflictException;
import com.incicop.incident.exception.ForbiddenException;
import com.incicop.incident.exception.ResourceNotFoundException;
import com.incicop.incident.repository.IncidentActivityRepository;
import com.incicop.incident.repository.IncidentCommentRepository;
import com.incicop.incident.repository.IncidentRepository;
import com.incicop.incident.security.AuthenticatedUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class IncidentService {

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED_TRANSITIONS = Map.of(
            IncidentStatus.OPEN, Set.of(IncidentStatus.ASSIGNED),
            IncidentStatus.ASSIGNED, Set.of(IncidentStatus.IN_PROGRESS),
            IncidentStatus.IN_PROGRESS, Set.of(IncidentStatus.RESOLVED),
            IncidentStatus.RESOLVED, Set.of()
    );

    private final IncidentRepository incidentRepository;
    private final IncidentCommentRepository commentRepository;
    private final IncidentActivityRepository activityRepository;
    private final IncidentEventPublisher eventPublisher;

    public IncidentService(
            IncidentRepository incidentRepository,
            IncidentCommentRepository commentRepository,
            IncidentActivityRepository activityRepository,
            IncidentEventPublisher eventPublisher
    ) {
        this.incidentRepository = incidentRepository;
        this.commentRepository = commentRepository;
        this.activityRepository = activityRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public IncidentDetailResponse createIncident(CreateIncidentRequest request, AuthenticatedUser actor) {
        if (actor.role() != Role.USER) {
            throw new ForbiddenException("Only USER accounts can create incidents");
        }

        Incident incident = new Incident();
        incident.setTitle(request.title().trim());
        incident.setDescription(request.description().trim());
        incident.setPriority(request.priority());
        incident.setStatus(IncidentStatus.OPEN);
        incident.setCreatedByUserId(actor.userId());
        incident.setCreatedByName(actor.fullName());
        incident.setAssignedEngineerId(null);
        incident.setAssignedEngineerName(null);

        Incident saved = incidentRepository.save(incident);

        IncidentComment initialComment = saveComment(saved.getId(), actor, request.initialComment().trim());
        IncidentActivity activity = recordActivity(
                saved.getId(),
                ActivityType.INCIDENT_CREATED,
                actor,
                "Incident reported with priority " + saved.getPriority(),
                null,
                IncidentStatus.OPEN
        );

        return new IncidentDetailResponse(
                IncidentResponse.from(saved),
                List.of(CommentResponse.from(initialComment)),
                List.of(ActivityResponse.from(activity))
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<IncidentResponse> listIncidents(
            String scope,
            IncidentStatus status,
            Priority priority,
            int page,
            int size,
            AuthenticatedUser actor
    ) {
        String effectiveScope = resolveScope(scope, actor);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), 100);

        Specification<Incident> spec = buildListSpecification(effectiveScope, status, priority, actor);
        PageRequest pageable = PageRequest.of(
                boundedPage,
                boundedSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<Incident> result = incidentRepository.findAll(spec, pageable);
        List<IncidentResponse> items = result.getContent().stream().map(IncidentResponse::from).toList();
        return new PagedResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public IncidentDetailResponse getIncidentDetails(Long incidentId, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyViewAccess(incident, actor);

        List<CommentResponse> comments = commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
                .stream().map(CommentResponse::from).toList();
        List<ActivityResponse> activities = activityRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
                .stream().map(ActivityResponse::from).toList();

        return new IncidentDetailResponse(IncidentResponse.from(incident), comments, activities);
    }

    @Transactional
    public IncidentDetailResponse pickUpIncident(Long incidentId, AuthenticatedUser actor) {
        if (actor.role() != Role.ENGINEER && actor.role() != Role.ADMIN) {
            throw new ForbiddenException("Only ENGINEER or ADMIN accounts can pick up incidents");
        }
        return assignAtomically(incidentId, actor.userId(), actor.fullName(), actor);
    }

    @Transactional
    public IncidentDetailResponse assignIncident(Long incidentId, AssignIncidentRequest request, AuthenticatedUser actor) {
        if (actor.role() != Role.ADMIN) {
            throw new ForbiddenException("Only ADMIN accounts can assign incidents to specific engineers");
        }
        return assignAtomically(incidentId, request.engineerId(), request.engineerName().trim(), actor);
    }

    @Transactional
    public IncidentDetailResponse updateStatus(Long incidentId, UpdateStatusRequest request, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyAssignmentOrAdmin(incident, actor);

        IncidentStatus currentStatus = incident.getStatus();
        IncidentStatus targetStatus = request.status();

        if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(targetStatus)) {
            throw new ConflictException("Invalid status transition from " + currentStatus + " to " + targetStatus);
        }

        if (targetStatus == IncidentStatus.ASSIGNED) {
            throw new ConflictException("Use pickup or assign endpoint to assign an OPEN incident");
        }

        if (targetStatus == IncidentStatus.RESOLVED) {
            return resolveInternal(incident, request.comment(), actor);
        }

        // Transition ASSIGNED -> IN_PROGRESS
        incident.setStatus(IncidentStatus.IN_PROGRESS);
        incident.setUpdatedAt(Instant.now());
        Incident updated = incidentRepository.save(incident);

        if (StringUtils.hasText(request.comment())) {
            saveComment(updated.getId(), actor, request.comment().trim());
        }

        recordActivity(
                updated.getId(),
                ActivityType.STATUS_CHANGED,
                actor,
                "Investigation started (" + currentStatus + " -> " + targetStatus + ")",
                currentStatus,
                targetStatus
        );

        return loadDetail(updated);
    }

    @Transactional
    public IncidentDetailResponse resolveIncident(Long incidentId, ResolveIncidentRequest request, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyAssignmentOrAdmin(incident, actor);

        if (incident.getStatus() != IncidentStatus.IN_PROGRESS) {
            throw new ConflictException("Incident must be IN_PROGRESS before it can be resolved (current: " + incident.getStatus() + ")");
        }

        return resolveInternal(incident, request.resolutionComment(), actor);
    }

    @Transactional
    public CommentResponse addComment(Long incidentId, AddCommentRequest request, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyCommentAccess(incident, actor);

        String trimmed = request.content().trim();
        IncidentComment savedComment = saveComment(incidentId, actor, trimmed);
        incident.setUpdatedAt(Instant.now());
        incidentRepository.save(incident);

        recordActivity(
                incidentId,
                ActivityType.COMMENT_ADDED,
                actor,
                "Comment added by " + actor.fullName() + " (" + actor.role() + ")",
                null,
                null
        );

        return CommentResponse.from(savedComment);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(Long incidentId, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyViewAccess(incident, actor);
        return commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
                .stream().map(CommentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getActivities(Long incidentId, AuthenticatedUser actor) {
        Incident incident = findIncidentOrThrow(incidentId);
        verifyViewAccess(incident, actor);
        return activityRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
                .stream().map(ActivityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IncidentStatsResponse getStats(AuthenticatedUser actor) {
        if (actor.role() == Role.USER) {
            long total = incidentRepository.countByCreatedByUserId(actor.userId());
            long open = incidentRepository.countByCreatedByUserIdAndStatus(actor.userId(), IncidentStatus.OPEN);
            long assigned = incidentRepository.countByCreatedByUserIdAndStatus(actor.userId(), IncidentStatus.ASSIGNED);
            long inProgress = incidentRepository.countByCreatedByUserIdAndStatus(actor.userId(), IncidentStatus.IN_PROGRESS);
            long resolved = incidentRepository.countByCreatedByUserIdAndStatus(actor.userId(), IncidentStatus.RESOLVED);
            return new IncidentStatsResponse(total, open, assigned, inProgress, resolved);
        }

        if (actor.role() == Role.ENGINEER) {
            long unassigned = incidentRepository.countByStatusAndAssignedEngineerIdIsNull(IncidentStatus.OPEN);
            long assigned = incidentRepository.countByAssignedEngineerIdAndStatus(actor.userId(), IncidentStatus.ASSIGNED);
            long inProgress = incidentRepository.countByAssignedEngineerIdAndStatus(actor.userId(), IncidentStatus.IN_PROGRESS);
            long resolved = incidentRepository.countByAssignedEngineerIdAndStatus(actor.userId(), IncidentStatus.RESOLVED);
            return new IncidentStatsResponse(assigned + inProgress + resolved, unassigned, assigned, inProgress, resolved);
        }

        long total = incidentRepository.count();
        long open = incidentRepository.countByStatus(IncidentStatus.OPEN);
        long assigned = incidentRepository.countByStatus(IncidentStatus.ASSIGNED);
        long inProgress = incidentRepository.countByStatus(IncidentStatus.IN_PROGRESS);
        long resolved = incidentRepository.countByStatus(IncidentStatus.RESOLVED);
        return new IncidentStatsResponse(total, open, assigned, inProgress, resolved);
    }

    private IncidentDetailResponse assignAtomically(
            Long incidentId,
            Long engineerId,
            String engineerName,
            AuthenticatedUser actor
    ) {
        Instant now = Instant.now();
        int updatedRows = incidentRepository.claimUnassignedIncident(
                incidentId,
                engineerId,
                engineerName,
                IncidentStatus.OPEN,
                IncidentStatus.ASSIGNED,
                now
        );

        if (updatedRows == 0) {
            if (!incidentRepository.existsById(incidentId)) {
                throw new ResourceNotFoundException("Incident not found with id: " + incidentId);
            }
            throw new ConflictException("Incident #" + incidentId + " is already assigned or no longer OPEN");
        }

        Incident updated = findIncidentOrThrow(incidentId);
        recordActivity(
                incidentId,
                ActivityType.INCIDENT_ASSIGNED,
                actor,
                "Assigned to engineer " + engineerName,
                IncidentStatus.OPEN,
                IncidentStatus.ASSIGNED
        );

        eventPublisher.publishIncidentAssigned(new IncidentAssignedEvent(
                UUID.randomUUID().toString(),
                "INCIDENT_ASSIGNED",
                updated.getId(),
                updated.getTitle(),
                updated.getPriority(),
                updated.getCreatedByUserId(),
                updated.getCreatedByName(),
                updated.getAssignedEngineerId(),
                updated.getAssignedEngineerName(),
                now
        ));

        return loadDetail(updated);
    }

    private IncidentDetailResponse resolveInternal(Incident incident, String resolutionComment, AuthenticatedUser actor) {
        if (incident.getAssignedEngineerId() == null) {
            throw new ConflictException("Incident must have an assigned engineer before it can be resolved");
        }
        if (!StringUtils.hasText(resolutionComment)) {
            throw new BadRequestException("A non-empty resolution comment is required to resolve an incident");
        }

        String trimmedComment = resolutionComment.trim();
        Instant now = Instant.now();
        IncidentStatus previousStatus = incident.getStatus();

        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolvedAt(now);
        incident.setUpdatedAt(now);
        Incident saved = incidentRepository.save(incident);

        saveComment(saved.getId(), actor, trimmedComment);
        recordActivity(
                saved.getId(),
                ActivityType.INCIDENT_RESOLVED,
                actor,
                "Incident resolved by " + actor.fullName(),
                previousStatus,
                IncidentStatus.RESOLVED
        );

        eventPublisher.publishIncidentResolved(new IncidentResolvedEvent(
                UUID.randomUUID().toString(),
                "INCIDENT_RESOLVED",
                saved.getId(),
                saved.getTitle(),
                saved.getPriority(),
                saved.getCreatedByUserId(),
                saved.getAssignedEngineerId(),
                saved.getAssignedEngineerName(),
                trimmedComment,
                now
        ));

        return loadDetail(saved);
    }

    private String resolveScope(String scope, AuthenticatedUser actor) {
        if (!StringUtils.hasText(scope)) {
            return switch (actor.role()) {
                case USER -> "mine";
                case ENGINEER -> "unassigned";
                case ADMIN -> "all";
            };
        }

        String normalized = scope.trim().toLowerCase();
        if (actor.role() == Role.USER && !"mine".equals(normalized)) {
            throw new ForbiddenException("USER accounts may only list their own incidents");
        }
        if (!Set.of("mine", "unassigned", "assigned_to_me", "all").contains(normalized)) {
            throw new BadRequestException("Unsupported scope: " + scope);
        }
        return normalized;
    }

    private Specification<Incident> buildListSpecification(
            String scope,
            IncidentStatus status,
            Priority priority,
            AuthenticatedUser actor
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            switch (scope) {
                case "mine" -> predicates.add(cb.equal(root.get("createdByUserId"), actor.userId()));
                case "unassigned" -> {
                    predicates.add(cb.equal(root.get("status"), IncidentStatus.OPEN));
                    predicates.add(cb.isNull(root.get("assignedEngineerId")));
                }
                case "assigned_to_me" -> predicates.add(cb.equal(root.get("assignedEngineerId"), actor.userId()));
                case "all" -> {
                    if (actor.role() == Role.ENGINEER) {
                        predicates.add(cb.or(
                                cb.equal(root.get("assignedEngineerId"), actor.userId()),
                                cb.and(
                                        cb.equal(root.get("status"), IncidentStatus.OPEN),
                                        cb.isNull(root.get("assignedEngineerId"))
                                )
                        ));
                    }
                }
                default -> throw new BadRequestException("Unsupported scope: " + scope);
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Incident findIncidentOrThrow(Long incidentId) {
        return incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));
    }

    private void verifyViewAccess(Incident incident, AuthenticatedUser actor) {
        if (actor.role() == Role.ADMIN) {
            return;
        }
        if (actor.role() == Role.USER) {
            if (!Objects.equals(incident.getCreatedByUserId(), actor.userId())) {
                throw new ForbiddenException("You can only view incidents you reported");
            }
            return;
        }
        boolean isUnassignedOpen = incident.getStatus() == IncidentStatus.OPEN && incident.getAssignedEngineerId() == null;
        boolean isAssignedToActor = Objects.equals(incident.getAssignedEngineerId(), actor.userId());
        if (!isUnassignedOpen && !isAssignedToActor) {
            throw new ForbiddenException("You can only view unassigned incidents or incidents assigned to you");
        }
    }

    private void verifyAssignmentOrAdmin(Incident incident, AuthenticatedUser actor) {
        if (actor.role() == Role.ADMIN) {
            return;
        }
        if (actor.role() == Role.ENGINEER && Objects.equals(incident.getAssignedEngineerId(), actor.userId())) {
            return;
        }
        throw new ForbiddenException("Only the assigned engineer or an administrator can modify this incident's status");
    }

    private void verifyCommentAccess(Incident incident, AuthenticatedUser actor) {
        if (actor.role() == Role.ADMIN) {
            return;
        }
        if (actor.role() == Role.USER && Objects.equals(incident.getCreatedByUserId(), actor.userId())) {
            return;
        }
        if (actor.role() == Role.ENGINEER && Objects.equals(incident.getAssignedEngineerId(), actor.userId())) {
            return;
        }
        throw new ForbiddenException("You do not have permission to comment on this incident");
    }

    private IncidentComment saveComment(Long incidentId, AuthenticatedUser actor, String content) {
        IncidentComment comment = new IncidentComment();
        comment.setIncidentId(incidentId);
        comment.setAuthorUserId(actor.userId());
        comment.setAuthorName(actor.fullName());
        comment.setAuthorRole(actor.role());
        comment.setContent(content);
        return commentRepository.save(comment);
    }

    private IncidentActivity recordActivity(
            Long incidentId,
            ActivityType type,
            AuthenticatedUser actor,
            String description,
            IncidentStatus oldStatus,
            IncidentStatus newStatus
    ) {
        IncidentActivity activity = new IncidentActivity();
        activity.setIncidentId(incidentId);
        activity.setActivityType(type);
        activity.setActorUserId(actor.userId());
        activity.setActorName(actor.fullName());
        activity.setActorRole(actor.role());
        activity.setDescription(description);
        activity.setOldStatus(oldStatus);
        activity.setNewStatus(newStatus);
        return activityRepository.save(activity);
    }

    private IncidentDetailResponse loadDetail(Incident incident) {
        List<CommentResponse> comments = commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incident.getId())
                .stream().map(CommentResponse::from).toList();
        List<ActivityResponse> activities = activityRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incident.getId())
                .stream().map(ActivityResponse::from).toList();
        return new IncidentDetailResponse(IncidentResponse.from(incident), comments, activities);
    }
}
