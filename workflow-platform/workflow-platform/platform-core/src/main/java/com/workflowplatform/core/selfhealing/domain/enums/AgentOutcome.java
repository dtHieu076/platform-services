package com.workflowplatform.core.selfhealing.domain.enums;

public enum AgentOutcome {
    RESOLVED_VERIFIED, // hành động + kiểm chứng PASS
    MITIGATED_UNVERIFIED, // đã hành động nhưng không chứng minh được
    HANDED_OFF, // chuyển người xử lý
    NO_ACTION_NEEDED; // tự khỏi, không cần action

    public boolean isSuccess() {
        return this == RESOLVED_VERIFIED || this == NO_ACTION_NEEDED;
    }
}