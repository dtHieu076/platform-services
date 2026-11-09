package com.workflowplatform.core.incident;

import com.workflowplatform.core.incident.dto.IncidentContracts.AddIncidentCommentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.BulkRetryIncidentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentCommentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentPageResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.ListIncidentsRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentResponse;
import com.workflowplatform.core.incident.service.IncidentService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;
    private final EnvironmentResolver environmentResolver;
    private final ActorContextPort actorContext;

    // ============================================================
    // QUERY
    // ============================================================

    @GetMapping
    public ResponseEntity<IncidentPageResponse> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) String incidentType,
            @RequestParam(required = false) Instant createdAfter,
            @RequestParam(required = false) Instant createdBefore,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) UUID lockedByServiceId) {

        UUID environmentId = environmentResolver.resolve(environment);

        ListIncidentsRequest request = new ListIncidentsRequest(
                page,
                pageSize,
                status,
                processDefinitionId,
                topicId,
                incidentType,
                createdAfter,
                createdBefore,
                sortBy,
                sortDir,
                lockedByServiceId);

        return ResponseEntity.ok(incidentService.list(environmentId, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentDetailResponse> get(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(incidentService.detail(environmentId, id));
    }

    // ============================================================
    // COMMAND — RETRY / RESOLVE / BULK
    // ============================================================

    @PostMapping("/{id}/retry")
    public ResponseEntity<RetryIncidentResponse> retry(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestBody RetryIncidentRequest request) {

        UUID environmentId = environmentResolver.resolve(environment);
        UUID actorId = currentActorId();

        return ResponseEntity.ok(incidentService.retry(environmentId, id, request, actorId));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ResolveIncidentResponse> resolve(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveIncidentRequest request) {

        UUID environmentId = environmentResolver.resolve(environment);
        UUID actorId = currentActorId();

        return ResponseEntity.ok(incidentService.resolve(environmentId, id, request, actorId));
    }

    @PostMapping("/bulk-retry")
    public ResponseEntity<BulkRetryIncidentResponse> bulkRetry(
            @RequestHeader("X-Environment") String environment,
            @RequestBody BulkRetryIncidentRequest request) {

        UUID environmentId = environmentResolver.resolve(environment);
        UUID actorId = currentActorId();

        return ResponseEntity.accepted()
                .body(incidentService.bulkRetry(environmentId, request, actorId));
    }

    // ============================================================
    // COMMENTS
    // ============================================================

    @GetMapping("/{id}/comments")
    public ResponseEntity<List<IncidentCommentResponse>> comments(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(incidentService.listComments(environmentId, id));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<IncidentCommentResponse> addComment(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody AddIncidentCommentRequest request) {

        UUID environmentId = environmentResolver.resolve(environment);
        UUID actorId = currentActorId();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incidentService.addComment(environmentId, id, request.content(), actorId));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @PathVariable UUID commentId) {

        UUID environmentId = environmentResolver.resolve(environment);
        incidentService.deleteComment(environmentId, id, commentId);
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // PRIVATE
    // ============================================================

    /** Fallback random UUID khi không có actor — giữ behavior cũ. */
    private UUID currentActorId() {
        return actorContext.findCurrentActor().map(ActorPrincipal::id).orElseGet(UUID::randomUUID);
    }
}