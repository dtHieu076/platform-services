package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import java.util.UUID;

public interface FailureLifecycleService {

    /** Chuyển trạng thái có kiểm tra ma trận hợp lệ, luôn ghi failure_transitions. */
    void transition(UUID failureId, FailureStatus to, String reason, UUID actorId);

    /** Shorthand — dùng bởi controller và approval callback. */
    default void escalate(UUID failureId, String reason, UUID actorId) {
        transition(failureId, FailureStatus.ESCALATED, reason, actorId);
    }

    /** Shorthand — operator đóng thủ công từ bất kỳ trạng thái active. */
    default void resolveManually(UUID failureId, String note, UUID actorId) {
        transition(failureId, FailureStatus.RESOLVED,
                note == null ? "manual resolve" : note, actorId);
    }
}