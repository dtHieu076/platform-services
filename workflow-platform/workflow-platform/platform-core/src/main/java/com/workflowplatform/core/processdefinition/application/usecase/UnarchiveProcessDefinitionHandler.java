package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.UnarchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.UnarchiveProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessUnarchivePolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Handler điều phối Use Case khôi phục quy trình:
 * 1. Đọc Aggregate ProcessDefinition.
 * 2. Kiểm tra Policy (đang archived, trong hạn ân hạn 30 ngày, độ dài lý do >= 20).
 * 3. Nếu quá 30 ngày -> Ném UNARCHIVE_GRACE_PERIOD_EXCEEDED (422) và KHÔNG ghi audit log.
 * 4. Chuyển trạng thái Aggregate sang ACTIVE, xóa trắng thông tin archive và lưu CSDL.
 * 5. Ghi Audit Log hành vi process.unarchive.
 */
public final class UnarchiveProcessDefinitionHandler implements UnarchiveProcessDefinitionUseCase {

    private final ProcessDefinitionRepositoryPort definitions;
    private final ProcessDefinitionVersionRepositoryPort versions;
    private final ProcessTagRepositoryPort tags;
    private final ProcessInstanceCounterPort counters;
    private final ProcessDefinitionAuditPort audit;
    private final ProcessUnarchivePolicy policy;
    private final ProcessDefinitionViewMapper mapper;
    private final ProcessDefinitionVersionViewMapper versionMapper;
    private final TeamLookupPort teams;
    private final Clock clock;

    public UnarchiveProcessDefinitionHandler(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessDefinitionAuditPort audit,
            ProcessUnarchivePolicy policy,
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
    public ProcessDefinitionDetailView execute(UnarchiveProcessDefinitionCommand input) {
        ProcessDefinition definition = definitions.findById(input.processDefinitionId())
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

        Instant now = clock.instant();

        // 1. Kiểm tra chính sách khôi phục và thời hạn ân hạn 30 ngày
        policy.validateUnarchive(
                definition.status().archived(),
                definition.archivedAt(),
                now,
                input.reason());

        // 2. Thực thi khôi phục trên Aggregate và lưu CSDL
        ProcessDefinition saved = definitions.save(definition.unarchive(now));

        // 3. Ghi nhận Audit Log
        audit.unarchived(input.actorId(), saved.id().value(), input.reason());

        // 4. Trả về Detail View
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