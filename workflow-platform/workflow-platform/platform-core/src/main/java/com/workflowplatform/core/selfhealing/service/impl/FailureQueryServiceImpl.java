package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureFindingEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureTransitionEntity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.dto.mapper.FailureMapper;
import com.workflowplatform.core.selfhealing.dto.request.ListFailuresRequest;
import com.workflowplatform.core.selfhealing.dto.response.FailureDetailResponse;
import com.workflowplatform.core.selfhealing.dto.response.FailureListItemResponse;
import com.workflowplatform.core.selfhealing.dto.response.FailureSummaryResponse;
import com.workflowplatform.core.selfhealing.dto.response.FailureTransitionResponse;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.FailureFindingRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.FailureTransitionRepository;
import com.workflowplatform.core.selfhealing.repository.specification.FailureSpecification;
import com.workflowplatform.core.selfhealing.service.FailureQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.dto.response.FailureSummaryResponse;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FailureQueryServiceImpl implements FailureQueryService {

    private final FailureRepository failures;
    private final FailureFindingRepository findings;
    private final FailureTransitionRepository transitions;
    private final AgentSessionRepository agentSessions;
    private final LookupService lookup;
    private final ProcessDefinitionRepository processDefinitions;
    private final BpmnElementNameResolver bpmnElementNameResolver;
    private final ClockPort clock;

    @Override
    public PagedFailures list(UUID environmentId, ListFailuresRequest req) {
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(req, "request");

        var pageable = PageRequest.of(
                req.safePage() - 1, req.safePageSize(), Sort.by(Sort.Direction.DESC, "detectedAt"));
        var spec = FailureSpecification.fromRequest(environmentId, req);
        Page<FailureEntity> page = failures.findAll(spec, pageable);

        List<FailureEntity> content = page.getContent();
        Set<UUID> pdIds = content.stream()
                .map(FailureEntity::getProcessDefinitionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, String> processNameById = new HashMap<>();
        if (!pdIds.isEmpty()) {
            for (ProcessDefinitionEntity pd : processDefinitions.findAllById(pdIds)) {
                processNameById.put(pd.getId(), pd.getName());
            }
        }

        // NEW — enrich với agent session stats
        Map<UUID, AgentSessionStat> sessionStatsById = loadAgentSessionStats(content);

        List<FailureListItemResponse> items = content.stream()
                .map(entity -> {
                    String processName = processNameById.get(entity.getProcessDefinitionId());
                    String elementName = resolveElementName(entity);
                    AgentSessionStat stat = sessionStatsById.get(entity.getId());
                    return FailureMapper.toListItem(
                            entity,
                            processName,
                            elementName,
                            stat == null ? 0 : stat.count(),
                            stat == null ? null : stat.lastStatus(),
                            stat == null ? null : stat.lastOutcome());
                })
                .toList();

        return new PagedFailures(items, page.getTotalElements(), req.safePage(), req.safePageSize());
    }

    /**
     * NEW — implementation cho summary endpoint.
     */
    @Override
    public FailureSummaryResponse summary(UUID environmentId) {
        Objects.requireNonNull(environmentId, "environmentId");

        long pendingApproval = failures.countByEnvironmentIdAndStatus(
                environmentId, FailureStatus.AWAITING_APPROVAL);

        long investigating = failures.countByEnvironmentIdAndStatusIn(
                environmentId,
                Set.of(FailureStatus.DETECTED,
                        FailureStatus.INVESTIGATING,
                        FailureStatus.REMEDIATING,
                        FailureStatus.VERIFYING));

        Instant since = clock.now().minusSeconds(24 * 3600);
        List<FailureEntity> resolvedList = failures.findResolvedSince(environmentId, since);

        long resolved24h = resolvedList.size();

        double mttrSeconds = 0.0;
        if (!resolvedList.isEmpty()) {
            long totalSeconds = 0L;
            int count = 0;
            for (FailureEntity f : resolvedList) {
                if (f.getDetectedAt() == null || f.getResolvedAt() == null)
                    continue;
                totalSeconds += java.time.Duration.between(
                        f.getDetectedAt(), f.getResolvedAt()).getSeconds();
                count++;
            }
            if (count > 0)
                mttrSeconds = (double) totalSeconds / count;
        }

        return new FailureSummaryResponse(
                pendingApproval, investigating, resolved24h, mttrSeconds);
    }

    /**
     * Batch load agent session aggregate cho list failures — tránh N+1 query.
     */
    private Map<UUID, AgentSessionStat> loadAgentSessionStats(List<FailureEntity> failures) {
        if (failures.isEmpty())
            return Map.of();

        List<UUID> failureIds = failures.stream()
                .map(FailureEntity::getId)
                .toList();

        Map<UUID, Long> countById = new HashMap<>();
        for (Object[] row : agentSessions.countByFailureIds(failureIds)) {
            UUID id = (UUID) row[0];
            Long count = (Long) row[1];
            countById.put(id, count);
        }

        Map<UUID, AgentSessionStat> result = new HashMap<>();
        for (AgentSessionEntity latest : agentSessions.findLatestForFailures(failureIds)) {
            Long count = countById.get(latest.getFailureId());
            result.put(latest.getFailureId(), new AgentSessionStat(
                    count == null ? 0 : count.intValue(),
                    latest.getStatus() == null ? null : latest.getStatus().name(),
                    latest.getOutcome() == null ? null : latest.getOutcome().name()));
        }

        // Trường hợp failure có count nhưng latest không lấy được (rất hiếm) — vẫn ghi count
        for (var entry : countById.entrySet()) {
            result.putIfAbsent(entry.getKey(), new AgentSessionStat(
                    entry.getValue().intValue(), null, null));
        }

        return result;
    }

    private record AgentSessionStat(int count, String lastStatus, String lastOutcome) {
    }

    @Override
    public FailureDetailResponse detail(UUID environmentId, UUID failureId) {
        FailureEntity f = failures
                .findById(failureId)
                .filter(e -> Objects.equals(e.getEnvironmentId(), environmentId))
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));

        List<FailureFindingEntity> fs = findings.findByFailureIdOrderByCreatedAtAsc(failureId);
        String ownerTeamName = f.getOwnerTeamId() == null
                ? null
                : lookup.findTeamById(f.getOwnerTeamId()).map(t -> t.displayName()).orElse(null);
        String processName = f.getProcessDefinitionId() == null
                ? null
                : processDefinitions
                        .findById(f.getProcessDefinitionId())
                        .map(ProcessDefinitionEntity::getName)
                        .orElse(null);
        String elementName = resolveElementName(f);

        List<FailureTransitionEntity> transitionEntities = transitions.findByFailureIdOrderByOccurredAtAsc(failureId);
        List<FailureTransitionResponse> transitionDtos = transitionEntities.stream().map(FailureMapper::toTransition)
                .toList();

        return FailureMapper.toDetail(
                f, fs, ownerTeamName, processName, elementName, transitionDtos);
    }

    @Override
    public List<FailureTransitionEntity> transitions(UUID environmentId, UUID failureId) {
        boolean exists = failures
                .findById(failureId)
                .filter(e -> Objects.equals(e.getEnvironmentId(), environmentId))
                .isPresent();
        if (!exists) {
            throw BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found");
        }
        return transitions.findByFailureIdOrderByOccurredAtAsc(failureId);
    }

    private String resolveElementName(FailureEntity e) {
        if (e.getProcessDefinitionId() == null
                || e.getProcessDefinitionVersion() == null
                || e.getElementId() == null) {
            return null;
        }
        try {
            return bpmnElementNameResolver.nameOf(
                    e.getProcessDefinitionId(), e.getProcessDefinitionVersion(), e.getElementId());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}