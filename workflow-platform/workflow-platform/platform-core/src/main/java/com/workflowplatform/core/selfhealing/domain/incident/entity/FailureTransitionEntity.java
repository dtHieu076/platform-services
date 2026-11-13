package com.workflowplatform.core.selfhealing.domain.incident.entity;

import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "failure_transitions")
@Getter
@Setter
@NoArgsConstructor
public class FailureTransitionEntity {

    @Id
    private UUID id;

    @Column(name = "failure_id", nullable = false)
    private UUID failureId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 32)
    private FailureStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 32)
    private FailureStatus toStatus;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "actor_type", length = 32)
    private String actorType;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    public static FailureTransitionEntity create(
            UUID failureId,
            FailureStatus from,
            FailureStatus to,
            String reason,
            UUID actorId,
            String actorType,
            Instant now) {
        FailureTransitionEntity e = new FailureTransitionEntity();
        e.setId(UUID.randomUUID());
        e.setFailureId(failureId);
        e.setFromStatus(from);
        e.setToStatus(to);
        e.setReason(reason);
        e.setActorId(actorId);
        e.setActorType(actorType);
        e.setOccurredAt(now);
        return e;
    }
}
