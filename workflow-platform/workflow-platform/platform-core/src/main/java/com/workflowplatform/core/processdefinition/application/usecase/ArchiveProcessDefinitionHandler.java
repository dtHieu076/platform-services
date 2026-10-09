package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.ArchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.ArchiveProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessArchivePolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class ArchiveProcessDefinitionHandler implements ArchiveProcessDefinitionUseCase {

  private final ProcessDefinitionRepositoryPort definitions;
  private final ProcessDefinitionVersionRepositoryPort versions;
  private final ProcessTagRepositoryPort tags;
  private final ProcessInstanceCounterPort counters;
  private final ProcessInstanceBulkActionPort bulkActions;
  private final ProcessDefinitionAuditPort audit;
  private final ProcessArchivePolicy policy;
  private final ProcessDefinitionViewMapper mapper;
  private final ProcessDefinitionVersionViewMapper versionMapper;
  private final TeamLookupPort teams;
  private final Clock clock;

  @Override
  public ProcessDefinitionDetailView execute(ArchiveProcessDefinitionCommand input) {
    ProcessDefinition definition =
        definitions
            .findById(input.processDefinitionId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

    UUID defId = definition.id().value();
    long runningCount = counters.countRunningByDefinitionId(defId);

    // 1. Kiểm tra chính sách lưu trữ
    policy.validateArchive(runningCount > 0, input.force(), input.reason());

    // 2. Nếu là Force Archive -> Dừng cưỡng bức toàn bộ running instances
    if (runningCount > 0 && input.force()) {
      bulkActions.requestArchiveTermination(defId, input.reason(), input.actorId());
      runningCount = 0; // Sau khi dừng cưỡng bức, số instance đang chạy về 0
    }

    // 3. Thực thi lưu trữ mềm trên Aggregate và lưu CSDL
    Instant now = clock.instant();
    ProcessDefinition saved =
        definitions.save(definition.archive(input.actorId(), input.reason(), now));

    // 4. Ghi nhận Audit Log
    audit.archived(input.actorId(), saved.id().value(), input.reason());

    // 5. Trả về Detail View
    String ownerTeamName =
        saved.ownerTeamId() != null ? teams.displayName(saved.ownerTeamId().value()) : null;
    List<String> processTags = tags.findTagNames(defId);
    int incidentCount = (int) counters.countOpenIncidentsByDefinitionId(defId);

    var instanceStats =
        new ProcessDefinitionDetailView.ProcessInstanceStats(
            (long) runningCount,
            counters.countSuspendedByDefinitionId(defId),
            (long) incidentCount,
            counters.countCompletedByDefinitionId(defId));

    var versionViews =
        versions.findByDefinitionId(defId).stream()
            .map(v -> versionMapper.toSummary(v, null))
            .toList();

    return mapper.toDetail(saved, ownerTeamName, processTags, versionViews, instanceStats);
  }
}
