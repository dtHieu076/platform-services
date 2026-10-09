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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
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

  @Override
  public ProcessDefinitionDetailView execute(SuspendProcessDefinitionCommand input) {
    ProcessDefinition definition =
        definitions
            .findById(input.processDefinitionId())
            .orElseThrow(
                () ->
                    BusinessException.of(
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
      bulkActions.requestSuspendRunningInstances(
          input.processDefinitionId(), input.reason(), input.actorId());
    }

    // 3. Thực thi chuyển trạng thái trên Aggregate và lưu CSDL
    Instant now = clock.instant();
    ProcessDefinition saved = definitions.save(definition.suspend(now));

    // 4. Ghi nhận Audit Log
    audit.suspended(input.actorId(), saved.id().value(), input.reason());

    // 5. Trả về Detail View đầy đủ
    UUID defId = saved.id().value();
    String ownerTeamName =
        saved.ownerTeamId() != null ? teams.displayName(saved.ownerTeamId().value()) : null;
    List<String> processTags = tags.findTagNames(defId);

    var instanceStats =
        new ProcessDefinitionDetailView.ProcessInstanceStats(
            counters.countRunningByDefinitionId(defId),
            counters.countSuspendedByDefinitionId(defId),
            counters.countOpenIncidentsByDefinitionId(defId),
            counters.countCompletedByDefinitionId(defId));

    var versionViews =
        versions.findByDefinitionId(defId).stream()
            .map(v -> versionMapper.toSummary(v, null))
            .toList();

    return mapper.toDetail(saved, ownerTeamName, processTags, versionViews, instanceStats);
  }
}
