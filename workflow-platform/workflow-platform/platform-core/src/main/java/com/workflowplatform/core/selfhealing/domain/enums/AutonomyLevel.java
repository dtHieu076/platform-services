package com.workflowplatform.core.selfhealing.domain.enums;

public enum AutonomyLevel {
    L0, L1, L2;

    public boolean canAutoWrite(RiskTier tier, boolean hasVerifiedPrecedent) {
        return switch (this) {
            case L0 -> false;
            case L1 -> tier == RiskTier.LOW;
            case L2 -> tier == RiskTier.LOW
                    || (tier == RiskTier.MEDIUM && hasVerifiedPrecedent);
        };
    }
}
// Mức tự chủ theo env. L0 = chỉ đọc; L1 = LOW tự chạy; L2 = MEDIUM có precedent tự chạy.