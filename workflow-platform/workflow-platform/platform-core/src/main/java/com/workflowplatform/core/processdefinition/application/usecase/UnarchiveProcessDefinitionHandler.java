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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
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

  @Override
  public ProcessDefinitionDetailView execute(UnarchiveProcessDefinitionCommand input) {
    ProcessDefinition definition =
        definitions
            .findById(input.processDefinitionId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + input.processDefinitionId()));

    Instant now = clock.instant();

    // 1. Kiểm tra chính sách khôi phục và thời hạn ân hạn 30 ngày
    policy.validateUnarchive(
        definition.status().archived(), definition.archivedAt(), now, input.reason());

    // 2. Thực thi khôi phục trên Aggregate và lưu CSDL
    ProcessDefinition saved = definitions.save(definition.unarchive(now));

    // 3. Ghi nhận Audit Log
    audit.unarchived(input.actorId(), saved.id().value(), input.reason());

    // 4. Trả về Detail View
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
