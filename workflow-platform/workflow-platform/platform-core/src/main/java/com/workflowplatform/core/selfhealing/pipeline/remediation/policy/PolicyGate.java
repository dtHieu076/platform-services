package com.workflowplatform.core.selfhealing.pipeline.remediation.policy;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.entity.SelfHealingEnvironmentConfigEntity;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.domain.vo.PolicyDecision;
import com.workflowplatform.core.selfhealing.pipeline.agent.memory.CaseMemory;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PolicyGate {

    private final CaseMemory memory;

    public record PolicyInput(
            AgentSessionEntity session,
            FailureEntity failure,
            SelfHealingEnvironmentConfigEntity envCfg,
            AgentTool.ToolSpec toolSpec,
            Set<UUID> scopeInstanceIds,
            int currentWriteCount,
            int retriesOfIncident) {
    }

    public PolicyDecision evaluate(PolicyInput in) {
        var env = in.envCfg();
        var spec = in.toolSpec();

        // Rule 1: env tắt hoặc L0
        if (!env.isSelfhealingEnabled())
            return PolicyDecision.deny(1, "SELFHEALING_DISABLED");
        AutonomyLevel autonomy = AutonomyLevel.valueOf("L" + env.getAutonomyLevel());
        if (autonomy == AutonomyLevel.L0)
            return PolicyDecision.deny(1, "AUTONOMY_L0_READ_ONLY");

        // Rule 2: scope guard
        if (in.scopeInstanceIds() == null || in.scopeInstanceIds().isEmpty()) {
            return PolicyDecision.deny(2, "EMPTY_SCOPE");
        }
        Set<UUID> allowed = in.failure().getAffectedInstanceIds() == null
                ? Set.of()
                : new HashSet<>(in.failure().getAffectedInstanceIds());
        if (!allowed.containsAll(in.scopeInstanceIds())) {
            return PolicyDecision.deny(2, "OUT_OF_SCOPE");
        }

        // Rule 3: tool không có trong allowlist env
        if (env.getAllowedActions() == null
                || !env.getAllowedActions().contains(spec.name())) {
            return PolicyDecision.deny(3, "TOOL_NOT_ALLOWED:" + spec.name());
        }

        // Rule 4: vượt số write của env
        if (in.currentWriteCount() >= env.getMaxAttemptsPerFailure()) {
            return PolicyDecision.deny(4, "MAX_WRITES_EXCEEDED");
        }

        // Rule 5: HIGH risk
        if (spec.risk() == RiskTier.HIGH) {
            return PolicyDecision.needApproval(5, "HIGH_RISK_ACTION");
        }

        // Rule 6: CRITICAL failure
        if (in.failure().getSeverity() == FailureSeverity.CRITICAL) {
            return PolicyDecision.needApproval(6, "CRITICAL_FAILURE");
        }

        // Rule 7: blast radius
        if (in.scopeInstanceIds().size() > env.getAutoApproveMaxBlastRadius()) {
            return PolicyDecision.needApproval(7,
                    "BLAST_RADIUS:" + in.scopeInstanceIds().size()
                            + ">" + env.getAutoApproveMaxBlastRadius());
        }

        // Rule 8: MEDIUM + autonomy < L2 hoặc không có precedent
        if (spec.risk() == RiskTier.MEDIUM) {
            boolean hasPrecedent = memory.hasVerifiedPrecedent(
                    in.failure().getEnvironmentId(), in.failure().getFingerprint(), spec.name());
            if (autonomy.ordinal() < AutonomyLevel.L2.ordinal() || !hasPrecedent) {
                return PolicyDecision.needApproval(8,
                        "MEDIUM_RISK_NO_PRECEDENT_OR_LOW_AUTONOMY");
            }
        }

        // Rule 9: retry quá limit
        if ("retry_incident".equals(spec.name()) && in.retriesOfIncident() >= 2) {
            return PolicyDecision.deny(9, "RETRY_LIMIT_EXCEEDED");
        }

        // Rule 10: AUTO
        return PolicyDecision.auto(10, "POLICY_ALLOWS_AUTO");
    }
}