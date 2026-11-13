package com.workflowplatform.core.selfhealing.api.dto.mapper;

import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureDetailResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureListItemResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureTransitionResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FindingResponse;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureFindingEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureTransitionEntity;
import java.util.List;

public final class FailureMapper {

    private FailureMapper() {
    }

    public static FailureListItemResponse toListItem(
            FailureEntity e, String processName, String elementName,
            int agentSessionCount, String lastAgentSessionStatus, String lastAgentSessionOutcome) {
        if (e == null)
            return null;
        return new FailureListItemResponse(
                e.getId(),
                e.getFingerprint(),
                e.getType() == null ? null : e.getType().name(),
                e.getStatus() == null ? null : e.getStatus().name(),
                e.getSeverity() == null ? null : e.getSeverity().name(),
                e.getProcessDefinitionId(),
                processName,
                e.getProcessDefinitionVersion(),
                e.getElementId(),
                elementName,
                e.getJobType(),
                e.getErrorCode(),
                e.getNormalizedMessage(),
                e.getAffectedInstanceCount(),
                e.getClassificationSource() == null ? null : e.getClassificationSource().name(),
                e.getSlaDeadline(),
                e.getDetectedAt(),
                e.getTriagedAt(),
                e.getResolvedAt(),
                agentSessionCount,
                lastAgentSessionStatus,
                lastAgentSessionOutcome);
    }

    public static FailureDetailResponse toDetail(
            FailureEntity e,
            List<FailureFindingEntity> findings,
            String ownerTeamName,
            String processName,
            String elementName,
            List<FailureTransitionResponse> transitions) {
        if (e == null)
            return null;
        return new FailureDetailResponse(
                e.getId(),
                e.getEnvironmentId(),
                e.getFingerprint(),
                e.getType() == null ? null : e.getType().name(),
                e.getStatus() == null ? null : e.getStatus().name(),
                e.getSeverity() == null ? null : e.getSeverity().name(),
                e.getProcessDefinitionId(),
                processName,
                e.getProcessDefinitionVersion(),
                e.getElementId(),
                elementName,
                e.getJobType(),
                e.getErrorCode(),
                e.getNormalizedMessage(),
                e.getAffectedInstanceIds(),
                e.getAffectedInstanceCount(),
                e.getClassificationSource() == null ? null : e.getClassificationSource().name(),
                e.getDiagnosis(),
                e.getImpact(),
                e.getOwnerTeamId(),
                ownerTeamName,
                e.getSlaDeadline(),
                e.getDetectedAt(),
                e.getTriagedAt(),
                e.getResolvedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                findings == null ? List.of() : findings.stream().map(FailureMapper::toFinding).toList(),
                transitions);
    }

    public static FindingResponse toFinding(FailureFindingEntity f) {
        if (f == null)
            return null;
        return new FindingResponse(
                f.getId(),
                f.getEvidenceId(),
                f.getEvidenceGroup() == null ? null : f.getEvidenceGroup().name(),
                f.getContent(),
                f.getDataRef(),
                f.getConfidence(),
                f.getCreatedAt());
    }

    public static FailureTransitionResponse toTransition(FailureTransitionEntity t) {
        if (t == null)
            return null;
        return new FailureTransitionResponse(
                t.getId().toString(),
                t.getFromStatus() != null ? t.getFromStatus().name() : null,
                t.getToStatus().name(),
                t.getReason(),
                t.getActorType(),
                t.getActorId() != null ? t.getActorId().toString() : null,
                null,
                t.getOccurredAt());
    }
}