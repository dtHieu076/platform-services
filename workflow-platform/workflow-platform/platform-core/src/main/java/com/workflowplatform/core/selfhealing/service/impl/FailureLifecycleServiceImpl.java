package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureTransitionEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.FailureTransitionRepository;
import com.workflowplatform.core.selfhealing.service.FailureLifecycleService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class FailureLifecycleServiceImpl implements FailureLifecycleService {

    private static final Map<FailureStatus, Set<FailureStatus>> ALLOWED = Map.of(
            FailureStatus.DETECTED, Set.of(
                    FailureStatus.INVESTIGATING, FailureStatus.AWAITING_APPROVAL,
                    FailureStatus.REMEDIATING, FailureStatus.ESCALATED, FailureStatus.RESOLVED),
            FailureStatus.INVESTIGATING, Set.of(
                    FailureStatus.AWAITING_APPROVAL, FailureStatus.REMEDIATING,
                    FailureStatus.VERIFYING, FailureStatus.RESOLVED, FailureStatus.ESCALATED),
            FailureStatus.AWAITING_APPROVAL, Set.of(
                    FailureStatus.INVESTIGATING, FailureStatus.REMEDIATING,
                    FailureStatus.ESCALATED, FailureStatus.RESOLVED),
            FailureStatus.REMEDIATING, Set.of(
                    FailureStatus.VERIFYING, FailureStatus.INVESTIGATING,
                    FailureStatus.AWAITING_APPROVAL, FailureStatus.ESCALATED,
                    FailureStatus.RESOLVED),
            FailureStatus.VERIFYING, Set.of(
                    FailureStatus.RESOLVED, FailureStatus.ESCALATED, FailureStatus.INVESTIGATING),
            FailureStatus.ESCALATED, Set.of(
                    FailureStatus.RESOLVED, FailureStatus.INVESTIGATING, FailureStatus.DETECTED),
                    FailureStatus.RESOLVED, Set.of());

    private final FailureRepository failures;
    private final FailureTransitionRepository transitions;
    private final ClockPort clock;

    @Override
    public void transition(UUID failureId, FailureStatus to, String reason, UUID actorId) {
        FailureEntity f = loadOrThrow(failureId);
        FailureStatus from = f.getStatus();

        if (from == to)
            return;
        if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
            throw BusinessException.of(
                    ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_INVALID_TRANSITION_FROM_" + from + "_TO_" + to);
        }

        Instant now = clock.now();
        applyStatus(f, to, now);
        failures.save(f);

        transitions.save(FailureTransitionEntity.create(
                f.getId(), from, to,
                reason == null ? "transition" : reason,
                actorId,
                actorId == null ? "SYSTEM" : "USER",
                now));
    }

    private static void applyStatus(FailureEntity f, FailureStatus to, Instant now) {
        switch (to) {
            case INVESTIGATING -> {
                f.setStatus(to);
                f.setUpdatedAt(now);
            }
            case AWAITING_APPROVAL -> f.markAwaitingApproval(now);
            case REMEDIATING -> f.startRemediation(now);
            case VERIFYING -> f.startVerification(now);
            case RESOLVED -> f.forceResolved(now);
            case ESCALATED -> f.escalate(now);
            default -> {
                f.setStatus(to);
                f.setUpdatedAt(now);
            }
        }
    }

    private FailureEntity loadOrThrow(UUID failureId) {
        return failures.findById(failureId).orElseThrow(() -> BusinessException.of(
                ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found: " + failureId));
    }
}