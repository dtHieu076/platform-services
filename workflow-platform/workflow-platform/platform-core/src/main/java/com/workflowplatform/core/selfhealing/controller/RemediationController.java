package com.workflowplatform.core.selfhealing.controller;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.PolicyOutcome;
import com.workflowplatform.core.selfhealing.domain.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.domain.enums.RemediationStatus;
import com.workflowplatform.core.selfhealing.domain.vo.PolicyDecision;
import com.workflowplatform.core.selfhealing.dto.request.ApproveRemediationRequest;
import com.workflowplatform.core.selfhealing.dto.request.ExecuteRemediationRequest;
import com.workflowplatform.core.selfhealing.dto.request.RejectRemediationRequest;
import com.workflowplatform.core.selfhealing.dto.response.DryRunResponse;
import com.workflowplatform.core.selfhealing.dto.response.RemediationRunResponse;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.ToolRegistry;
import com.workflowplatform.core.selfhealing.pipeline.remediation.policy.PolicyGate;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.RemediationRunRepository;
import com.workflowplatform.core.selfhealing.service.RemediationService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/remediations")
@RequiredArgsConstructor
public class RemediationController {

    private final RemediationService service;
    private final FailureRepository failures;
    private final RemediationRunRepository runs; 
    private final PolicyGate gate;
    private final ToolRegistry tools;
    private final SelfHealingEnvironmentConfigService envConfig; 
    private final EnvironmentResolver environments;
    private final ActorContextPort actorContext;

    @GetMapping("/by-failure/{failureId}")
    public ResponseEntity<ApiResponse<List<RemediationRunResponse>>> listByFailure(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID failureId) {
        return ResponseEntity.ok(
                ApiResponse.success(service.listByFailure(environments.resolve(environment), failureId)));
    }

    @PostMapping("/{runId}/approve")
    public ResponseEntity<ApiResponse<RemediationRunResponse>> approve(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID runId,
            @RequestBody(required = false) ApproveRemediationRequest request) {
        UUID envId = environments.resolve(environment);
        UUID actorId = currentActorId();
        return ResponseEntity.ok(ApiResponse.success(service.approve(envId, runId, actorId)));
    }

    @PostMapping("/{runId}/reject")
    public ResponseEntity<ApiResponse<RemediationRunResponse>> reject(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID runId,
            @RequestBody(required = false) RejectRemediationRequest request) {
        UUID envId = environments.resolve(environment);
        UUID actorId = currentActorId();
        return ResponseEntity.ok(
                ApiResponse.success(
                        service.reject(envId, runId, actorId, request == null ? null : request.reason())));
    }

    @PostMapping("/execute/{failureId}")
    public ResponseEntity<ApiResponse<RemediationRunResponse>> executeManual(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID failureId,
            @RequestBody ExecuteRemediationRequest request) {
        UUID envId = environments.resolve(environment);
        UUID actorId = currentActorId();
        return ResponseEntity.ok(
                ApiResponse.success(service.executeManual(envId, failureId, request, actorId)));
    }

    @PostMapping("/dry-run/{failureId}")
    public ResponseEntity<ApiResponse<DryRunResponse>> dryRun(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID failureId,
            @RequestParam(required = false, defaultValue = "RETRY") String actionType) {
        UUID envId = environments.resolve(environment);
        FailureEntity failure = failures.findById(failureId)
                .filter(f -> envId.equals(f.getEnvironmentId()))
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));

        // 1. Action type do người dùng chọn cho dry-run (không đọc diagnosis legacy)
        RemediationActionType type;
        try {
            type = RemediationActionType.valueOf(actionType.toUpperCase());
        } catch (RuntimeException ex) {
            return ResponseEntity.ok(ApiResponse.success(new DryRunResponse(
                    actionType, Map.of(), "DENY", "UNKNOWN_ACTION_TYPE", false)));
        }

        // 2. Resolve tool theo actionType qua registry metadata
        AgentTool tool = tools.findByActionType(type).orElse(null);
        if (tool == null) {
            return ResponseEntity.ok(ApiResponse.success(new DryRunResponse(
                    type.name(), Map.of(), "DENY", "NO_EXECUTOR", false)));
        }
        AgentTool.ToolSpec spec = tool.spec();

        // 3. Build policy input (session null — dry-run không phải phiên agent)
        var env = envConfig.getOrCreate(envId);
        Set<UUID> scope = failure.getAffectedInstanceIds() == null
                ? Set.of()
                : new HashSet<>(failure.getAffectedInstanceIds());
        PolicyDecision decision = gate.evaluate(new PolicyGate.PolicyInput(
                null, failure, env, spec, scope, 0, countRetries(failureId)));

        return ResponseEntity.ok(ApiResponse.success(new DryRunResponse(
                type.name(),
                Map.of(),
                decision.outcome().name(),
                decision.reason(),
                decision.outcome() == PolicyOutcome.AUTO)));
    }

    // ── helpers ──

    /** Đếm số lần RETRY đã chạy thành công — dùng cho PolicyGate rule 9. */
    private int countRetries(UUID failureId) {
        return (int) runs.findByFailureIdOrderByCreatedAtDesc(failureId).stream()
                .filter(r -> r.getActionType() == RemediationActionType.RETRY)
                .filter(r -> r.getStatus() == RemediationStatus.SUCCEEDED
                        || r.getStatus() == RemediationStatus.VERIFIED)
                .count();
    }

    private UUID currentActorId() {
        return actorContext.findCurrentActor().map(ActorPrincipal::id).orElse(null);
    }

}