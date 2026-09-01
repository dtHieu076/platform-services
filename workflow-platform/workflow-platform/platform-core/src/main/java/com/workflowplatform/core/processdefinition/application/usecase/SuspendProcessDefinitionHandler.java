package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.SuspendProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.SuspendProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessSuspendPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Handler điều phối Use Case tạm ngưng định nghĩa quy trình:
 * 1. Đọc Aggregate ProcessDefinition.
 * 2. Kiểm tra Policy (không được archived, chưa bị suspend, độ dài lý do).
 * 3. Nếu chọn suspendRunningInstances -> gọi ProcessInstanceBulkActionPort
 * 4. Chuyển trạng thái Aggregate sang SUSPENDED và lưu lại.
 * 5. Ghi Audit Log hành vi process.suspend (BR-004).
 */
public final class SuspendProcessDefinitionHandler implements SuspendProcessDefinitionUseCase {

    private final ProcessDefinitionRepositoryPort definitions;
    private final ProcessDefinitionVersionRepositoryPort versions;
    private final ProcessTagRepositoryPort tags;
    private final ProcessInstanceCounterPort counters;
    private final ProcessInstanceBulkActionPort bulkActions;
    private final ProcessDefinitionAuditPort audit;
    private final ProcessSuspendPolicy policy;
    private final ProcessDefinitionViewMapper mapper;
    private final ProcessDefinitionVersionViewMapper versionMapper;
    private final TeamLookupPort teams;
    private final Clock clock;

    public SuspendProcessDefinitionHandler(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessInstanceBulkActionPort bulkActions,
            ProcessDefinitionAuditPort audit,
            ProcessSuspendPolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.versions = Objects.requireNonNull(versions, "versions");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.counters = Objects.requireNonNull(counters, "counters");
        this.bulkActions = Objects.requireNonNull(bulkActions, "bulkActions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.versionMapper = Objects.requireNonNull(versionMapper, "versionMapper");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ProcessDefinitionDetailView execute(SuspendProcessDefinitionCommand input) {
        ProcessDefinition definition = definitions.findById(input.processDefinitionId())
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

        // 1. Kiểm tra chính sách nghiệp vụ
        policy.validateSuspendable(
                definition.status().archived(),
                definition.status().name().equalsIgnoreCase("SUSPENDED"),
                input.reason(),
                input.suspendRunningInstances());

        // 2. Tùy chọn tạm ngưng running instances
        if (Boolean.TRUE.equals(input.suspendRunningInstances())) {
            bulkActions.requestSuspendRunningInstances(input.processDefinitionId(), input.reason(), input.actorId());
        }

        // 3. Thực thi chuyển trạng thái trên Aggregate và lưu CSDL
        Instant now = clock.instant();
        ProcessDefinition saved = definitions.save(definition.suspend(now));

        // 4. Ghi nhận Audit Log
        audit.suspended(input.actorId(), saved.id().value(), input.reason());

        // 5. Trả về Detail View đầy đủ
        UUID defId = saved.id().value();
        String ownerTeamName = saved.ownerTeamId() != null ? teams.displayName(saved.ownerTeamId().value()) : null;
        List<String> processTags = tags.findTagNames(defId);
        int runningCount = (int) counters.countRunningByDefinitionId(defId);
        int incidentCount = (int) counters.countOpenIncidentsByDefinitionId(defId);

        var versionViews = versions.findByDefinitionId(defId).stream()
                .map(v -> versionMapper.toView(v, null, false))
                .toList();

        return mapper.toDetail(
                saved,
                ownerTeamName,
                processTags,
                versionViews,
                runningCount,
                incidentCount);
    }
}