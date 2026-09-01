package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.ActivateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.ActivateProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessActivatePolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Handler điều phối Use Case kích hoạt lại quy trình:
 * 1. Đọc Aggregate ProcessDefinition.
 * 2. Kiểm tra Policy (không được archived, không phải đang active).
 * 3. Chuyển trạng thái Aggregate sang ACTIVE và lưu lại.
 * 4. Ghi Audit Log hành vi process.activate.
 */
public final class ActivateProcessDefinitionHandler implements ActivateProcessDefinitionUseCase {

    private final ProcessDefinitionRepositoryPort definitions;
    private final ProcessDefinitionVersionRepositoryPort versions;
    private final ProcessTagRepositoryPort tags;
    private final ProcessInstanceCounterPort counters;
    private final ProcessDefinitionAuditPort audit;
    private final ProcessActivatePolicy policy;
    private final ProcessDefinitionViewMapper mapper;
    private final ProcessDefinitionVersionViewMapper versionMapper;
    private final TeamLookupPort teams;
    private final Clock clock;

    public ActivateProcessDefinitionHandler(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessDefinitionAuditPort audit,
            ProcessActivatePolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.versions = Objects.requireNonNull(versions, "versions");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.counters = Objects.requireNonNull(counters, "counters");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.versionMapper = Objects.requireNonNull(versionMapper, "versionMapper");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ProcessDefinitionDetailView execute(ActivateProcessDefinitionCommand input) {
        ProcessDefinition definition = definitions.findById(input.processDefinitionId())
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

        // 1. Kiểm tra chính sách nghiệp vụ
        policy.validateActivatable(
                definition.status().archived(),
                definition.status().active());

        // 2. Chuyển trạng thái sang ACTIVE và lưu CSDL
        Instant now = clock.instant();
        ProcessDefinition saved = definitions.save(definition.activate(now));

        // 3. Ghi nhận Audit Log
        audit.activated(input.actorId(), saved.id().value(), input.reason());

        // 4. Trả về Detail View đầy đủ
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