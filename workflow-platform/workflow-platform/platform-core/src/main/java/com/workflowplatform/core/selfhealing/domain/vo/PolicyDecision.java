package com.workflowplatform.core.selfhealing.domain.vo;

import com.workflowplatform.core.selfhealing.domain.enums.PolicyOutcome;
import java.util.Objects;

public record PolicyDecision(PolicyOutcome outcome, int ruleId, String reason) {
    public PolicyDecision {
        Objects.requireNonNull(outcome, "outcome");
        reason = reason == null ? "" : reason;
    }

    public static PolicyDecision auto(int ruleId, String reason) {
        return new PolicyDecision(PolicyOutcome.AUTO, ruleId, reason);
    }

    public static PolicyDecision needApproval(int ruleId, String reason) {
        return new PolicyDecision(PolicyOutcome.NEED_APPROVAL, ruleId, reason);
    }

    public static PolicyDecision deny(int ruleId, String reason) {
        return new PolicyDecision(PolicyOutcome.DENY, ruleId, reason);
    }
}