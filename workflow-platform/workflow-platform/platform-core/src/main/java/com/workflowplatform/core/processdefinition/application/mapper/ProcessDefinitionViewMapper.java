package com.workflowplatform.core.processdefinition.application.mapper;

import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionSummaryView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionViewMapper {

  public ProcessDefinitionView toView(
      ProcessDefinition definition,
      String ownerTeamName,
      List<String> tags,
      long running,
      long incidents) {
    return new ProcessDefinitionView(
        definition.id().value(),
        definition.bpmnProcessId().value(),
        definition.name().value(),
        definition.description().value(),
        definition.status().name().toLowerCase(),
        definition.latestVersion().value(),
        definition.ownerTeamId() == null ? null : definition.ownerTeamId().value(),
        ownerTeamName,
        tags,
        running,
        incidents,
        definition.createdAt(),
        definition.updatedAt());
  }

  public ProcessDefinitionDetailView toDetail(
      ProcessDefinition definition,
      String ownerTeamName,
      List<String> tags,
      List<ProcessDefinitionVersionSummaryView> versions,
      ProcessDefinitionDetailView.ProcessInstanceStats instanceStats) {
    return new ProcessDefinitionDetailView(
        definition.id().value(),
        definition.bpmnProcessId().value(),
        definition.name().value(),
        definition.description().value(),
        definition.status().name().toLowerCase(),
        definition.latestVersion().value(),
        definition.ownerTeamId() == null ? null : definition.ownerTeamId().value(),
        ownerTeamName,
        tags,
        instanceStats,
        versions,
        definition.createdAt(),
        definition.updatedAt(),
        definition.archivedAt(),
        definition.archivedReason());
  }
}
