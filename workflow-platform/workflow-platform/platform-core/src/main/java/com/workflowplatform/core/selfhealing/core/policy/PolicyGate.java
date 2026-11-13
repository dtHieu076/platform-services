package com.workflowplatform.core.selfhealing.core.policy;

import com.workflowplatform.core.selfhealing.core.action.ActionDefinition;
import com.workflowplatform.core.selfhealing.core.agentruntime.CaseMemory;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AutonomyLevel;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.vo.PolicyDecision;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.domain.platform.entity.SelfHealingEnvironmentConfigEntity;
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
      ActionDefinition action,
      Set<UUID> scopeInstanceIds,
      int currentWriteCount,
      int retriesOfIncident) {}

  public PolicyDecision evaluate(PolicyInput in) {
    var env = in.envCfg();
    var action = in.action();

    // Rule 1: env tắt hoặc L0
    if (!env.isSelfhealingEnabled()) return PolicyDecision.deny(1, "SELFHEALING_DISABLED");
    AutonomyLevel autonomy = AutonomyLevel.valueOf("L" + env.getAutonomyLevel());
    if (autonomy == AutonomyLevel.L0) return PolicyDecision.deny(1, "AUTONOMY_L0_READ_ONLY");

    // Rule 2: scope guard
    if (in.scopeInstanceIds() == null || in.scopeInstanceIds().isEmpty()) {
      return PolicyDecision.deny(2, "EMPTY_SCOPE");
    }
    Set<UUID> allowed =
        in.failure().getAffectedInstanceIds() == null
            ? Set.of()
            : new HashSet<>(in.failure().getAffectedInstanceIds());
    if (!allowed.containsAll(in.scopeInstanceIds())) {
      return PolicyDecision.deny(2, "OUT_OF_SCOPE");
    }

    // Rule 3: action không có trong allowlist env (allowedActions chứa ActionDefinition.id)
    if (env.getAllowedActions() == null || !env.getAllowedActions().contains(action.id())) {
      return PolicyDecision.deny(3, "ACTION_NOT_ALLOWED:" + action.id());
    }

    // Rule 4: vượt số write của env
    if (in.currentWriteCount() >= env.getMaxAttemptsPerFailure()) {
      return PolicyDecision.deny(4, "MAX_WRITES_EXCEEDED");
    }

    // Rule 5: HIGH risk
    if (action.risk() == RiskTier.HIGH) {
      return PolicyDecision.needApproval(5, "HIGH_RISK_ACTION");
    }
    // Rule 6: CRITICAL failure
    if (in.failure().getSeverity() == FailureSeverity.CRITICAL) {
      return PolicyDecision.needApproval(6, "CRITICAL_FAILURE");
    }

    // Rule 7: blast radius
    if (in.scopeInstanceIds().size() > env.getAutoApproveMaxBlastRadius()) {
      return PolicyDecision.needApproval(
          7,
          "BLAST_RADIUS:"
              + in.scopeInstanceIds().size()
              + ">"
              + env.getAutoApproveMaxBlastRadius());
    }

    // Rule 8: MEDIUM + autonomy < L2 hoặc không có precedent
    if (action.risk() == RiskTier.MEDIUM) {
      boolean hasPrecedent =
          memory.hasVerifiedPrecedent(
              in.failure().getEnvironmentId(), in.failure().getFingerprint(), action.id());
      if (autonomy.ordinal() < AutonomyLevel.L2.ordinal() || !hasPrecedent) {
        return PolicyDecision.needApproval(8, "MEDIUM_RISK_NO_PRECEDENT_OR_LOW_AUTONOMY");
      }
    }

    // Rule 9: retry quá limit
    if (action.actionType() == RemediationActionType.RETRY && in.retriesOfIncident() >= 2) {
      return PolicyDecision.deny(9, "RETRY_LIMIT_EXCEEDED");
    }
    // Rule 10: AUTO
    return PolicyDecision.auto(10, "POLICY_ALLOWS_AUTO");
  }
}
