package com.workflowplatform.core.selfhealing.controller;

import com.workflowplatform.core.selfhealing.domain.entity.FailureTransitionEntity;
import com.workflowplatform.core.selfhealing.dto.request.EscalateFailureRequest;
import com.workflowplatform.core.selfhealing.dto.request.ListFailuresRequest;
import com.workflowplatform.core.selfhealing.dto.response.FailureDetailResponse;
import com.workflowplatform.core.selfhealing.dto.response.FailureListItemResponse;
import com.workflowplatform.core.selfhealing.dto.response.FailureSummaryResponse;
import com.workflowplatform.core.selfhealing.service.FailureLifecycleService;
import com.workflowplatform.core.selfhealing.service.FailureQueryService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/failures")
@RequiredArgsConstructor
public class FailureController {

    private final FailureQueryService queries;
    private final FailureLifecycleService lifecycle;
    private final EnvironmentResolver environments;
    private final ActorContextPort actorContext;

    @GetMapping
    public ResponseEntity<PageResponse<FailureListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) List<String> severity,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) String elementId,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String fingerprint,
            @RequestParam(required = false) Instant detectedAfter,
            @RequestParam(required = false) Instant detectedBefore) {

        UUID envId = environments.resolve(environment);
        var req = new ListFailuresRequest(
                page,
                pageSize,
                status,
                severity,
                type,
                processDefinitionId,
                elementId,
                jobType,
                fingerprint,
                detectedAfter,
                detectedBefore);
        var result = queries.list(envId, req);
        return ResponseEntity.ok(
                PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<FailureSummaryResponse>> summary(
            @RequestHeader("X-Environment") String environment) {
        UUID envId = environments.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(queries.summary(envId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FailureDetailResponse>> detail(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID envId = environments.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(queries.detail(envId, id)));
    }

    @GetMapping("/{id}/transitions")
    public ResponseEntity<ApiResponse<List<FailureTransitionEntity>>> transitions(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID envId = environments.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(queries.transitions(envId, id)));
    }

    @PostMapping("/{id}/escalate")
    public ResponseEntity<Void> escalate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestBody(required = false) EscalateFailureRequest request) {
        environments.resolve(environment);
        UUID actorId = currentActorId();
        lifecycle.escalate(id, request == null ? null : request.reason(), actorId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<Void> resolve(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(required = false) String note) {
        environments.resolve(environment);
        UUID actorId = currentActorId();
        lifecycle.resolveManually(id, note, actorId);
        return ResponseEntity.noContent().build();
    }

    private UUID currentActorId() {
        return actorContext.findCurrentActor().map(ActorPrincipal::id).orElse(null);
    }
}
