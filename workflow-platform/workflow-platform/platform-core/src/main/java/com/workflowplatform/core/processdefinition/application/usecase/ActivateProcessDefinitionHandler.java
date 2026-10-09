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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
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

  @Override
  public ProcessDefinitionDetailView execute(ActivateProcessDefinitionCommand input) {
    ProcessDefinition definition =
        definitions
            .findById(input.processDefinitionId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

    // 1. Kiểm tra chính sách nghiệp vụ
    policy.validateActivatable(definition.status().archived(), definition.status().active());

    // 2. Chuyển trạng thái sang ACTIVE và lưu CSDL
    Instant now = clock.instant();
    ProcessDefinition saved = definitions.save(definition.activate(now));

    // 3. Ghi nhận Audit Log
    audit.activated(input.actorId(), saved.id().value(), input.reason());

    // 4. Trả về Detail View đầy đủ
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
