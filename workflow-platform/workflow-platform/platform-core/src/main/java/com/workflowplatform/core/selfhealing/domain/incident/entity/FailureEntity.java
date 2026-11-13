package com.workflowplatform.core.selfhealing.domain.incident.entity;

import com.workflowplatform.core.selfhealing.domain.incident.enums.ClassificationSource;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "failures")
@Getter
@Setter
@NoArgsConstructor
public class FailureEntity {

    @Id
    private UUID id;

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "fingerprint", nullable = false, length = 64)
    private String fingerprint;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private FailureType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private FailureStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 16)
    private FailureSeverity severity;

    @Column(name = "process_definition_id")
    private UUID processDefinitionId;

    @Column(name = "process_definition_version")
    private Integer processDefinitionVersion;

    @Column(name = "element_id", length = 255)
    private String elementId;

    @Column(name = "job_type", length = 255)
    private String jobType;

    @Column(name = "error_code", length = 255)
    private String errorCode;

    @Column(name = "normalized_message", columnDefinition = "TEXT")
    private String normalizedMessage;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "affected_instance_ids", nullable = false, columnDefinition = "jsonb")
    private List<UUID> affectedInstanceIds;

    @Column(name = "affected_instance_count", nullable = false)
    private int affectedInstanceCount;

    @Column(name = "current_session_id")
    private UUID currentSessionId;

    @Column(name = "context_pack_ref", length = 255)
    private String contextPackRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "classification_source", length = 16)
    private ClassificationSource classificationSource;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "diagnosis", columnDefinition = "jsonb")
    private Map<String, Object> diagnosis;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "impact", columnDefinition = "jsonb")
    private Map<String, Object> impact;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;

    @Column(name = "sla_deadline")
    private Instant slaDeadline;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "triaged_at")
    private Instant triagedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static FailureEntity createNew(
            UUID environmentId,
            String fingerprint,
            FailureType type,
            FailureSeverity severity,
            UUID processDefinitionId,
            Integer processDefinitionVersion,
            String elementId,
            String jobType,
            String errorCode,
            String normalizedMessage,
            UUID ownerTeamId,
            Instant slaDeadline,
            UUID createdBy,
            Instant now) {

        FailureEntity e = new FailureEntity();
        e.setId(UUID.randomUUID());
        e.setEnvironmentId(environmentId);
        e.setFingerprint(fingerprint);
        e.setType(type);
        e.setStatus(FailureStatus.DETECTED);
        e.setSeverity(severity == null ? FailureSeverity.MEDIUM : severity);
        e.setProcessDefinitionId(processDefinitionId);
        e.setProcessDefinitionVersion(processDefinitionVersion);
        e.setElementId(elementId);
        e.setJobType(jobType);
        e.setErrorCode(errorCode);
        e.setNormalizedMessage(normalizedMessage);
        e.setAffectedInstanceIds(new ArrayList<>());
        e.setAffectedInstanceCount(0);
        e.setOwnerTeamId(ownerTeamId);
        e.setSlaDeadline(slaDeadline);
        e.setDetectedAt(now);
        e.setCreatedBy(createdBy);
        e.setCreatedAt(now);
        e.setUpdatedAt(now);

        return e;
    }

    public void addAffectedInstance(UUID processInstanceId) {
        if (processInstanceId == null)
            return;
        if (affectedInstanceIds == null)
            affectedInstanceIds = new ArrayList<>();
        if (!affectedInstanceIds.contains(processInstanceId)) {
            affectedInstanceIds.add(processInstanceId);
            affectedInstanceCount = affectedInstanceIds.size();
        }
    }

    public void forceResolved(Instant now) {
        if (this.status == FailureStatus.RESOLVED)
            return;
        this.status = FailureStatus.RESOLVED;
        this.resolvedAt = now;
        this.updatedAt = now;
    }

    public void markAwaitingApproval(Instant now) {
        if (status != FailureStatus.DETECTED
                && status != FailureStatus.INVESTIGATING
                && status != FailureStatus.REMEDIATING
                && status != FailureStatus.VERIFYING) {
            throw BusinessException.of(
                    ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_CANNOT_AWAIT_APPROVAL_FROM_" + status);
        }
        this.status = FailureStatus.AWAITING_APPROVAL;
        this.updatedAt = now;
    }

    public void startRemediation(Instant now) {
        if (status != FailureStatus.DETECTED
                && status != FailureStatus.AWAITING_APPROVAL
                && status != FailureStatus.INVESTIGATING) {
            throw BusinessException.of(
                    ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_CANNOT_START_REMEDIATION_FROM_" + status);
        }
        this.status = FailureStatus.REMEDIATING;
        this.updatedAt = now;
    }

    public void startVerification(Instant now) {
        if (status != FailureStatus.REMEDIATING
                && status != FailureStatus.INVESTIGATING) {
            throw BusinessException.of(
                    ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_CANNOT_START_VERIFICATION_FROM_" + status);
        }
        this.status = FailureStatus.VERIFYING;
        this.updatedAt = now;
    }

    public void markResolved(Instant now) {
        requireStatus(FailureStatus.VERIFYING);
        this.status = FailureStatus.RESOLVED;
        this.resolvedAt = now;
        this.updatedAt = now;
    }

    public void markVerificationFailed(Instant now) {
        requireStatus(FailureStatus.VERIFYING);
        this.status = FailureStatus.INVESTIGATING;
        this.updatedAt = now;
    }

    // Đoạn mới (bổ sung thêm hàm reopen)
    public void escalate(Instant now) {
        if (this.status == FailureStatus.RESOLVED) {
            throw BusinessException.of(ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_FAILURE_ALREADY_TERMINAL");
        }
        if (this.status == FailureStatus.ESCALATED)
            return;
        this.status = FailureStatus.ESCALATED;
        this.updatedAt = now;
    }

    /**
     * Mở lại failure đã bị ESCALATED khi có tín hiệu lỗi mới.
     * Đưa về DETECTED để FailureTriageWorker có thể nhặt lên và kích hoạt lại Agent.
     */
    public void reopen(Instant now) {
        if (this.status != FailureStatus.ESCALATED) {
            throw BusinessException.of(ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_CANNOT_REOPEN_FROM_" + status);
        }
        this.status = FailureStatus.DETECTED;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return !status.isTerminal();
    }

    private void requireStatus(FailureStatus expected) {
        if (status != expected) {
            throw BusinessException.of(
                    ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "SELF_HEALING_INVALID_TRANSITION_EXPECTED_" + expected + "_GOT_" + status);
        }
    }
}
