package com.workflowplatform.core.processdefinition.application.mapper;

import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionSummaryView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionVersionViewMapper {

  /** Full view (kèm bpmnContent khi includeBpmnContent = true). Dùng cho C2 (Get Version). */
  public ProcessDefinitionVersionView toView(
      ProcessDefinitionVersion v, String deployedByName, boolean includeBpmnContent) {
    return new ProcessDefinitionVersionView(
        v.versionNumber().value(),
        v.zeebeDeploymentKey().value(),
        v.zeebeProcessDefinitionKey().value(),
        v.deploySource().name().toLowerCase(),
        v.deployedBy(),
        deployedByName,
        v.deployedAt(),
        v.changeSummary() == null ? null : v.changeSummary().value(),
        includeBpmnContent ? v.bpmnContent().value() : null);
  }

  /** Summary view (không có bpmnContent). Dùng cho danh sách version trong C1 (Get Detail). */
  public ProcessDefinitionVersionSummaryView toSummary(
      ProcessDefinitionVersion v, String deployedByName) {
    return new ProcessDefinitionVersionSummaryView(
        v.versionNumber().value(),
        v.zeebeDeploymentKey().value(),
        v.zeebeProcessDefinitionKey().value(),
        v.deploySource().name().toLowerCase(),
        v.deployedBy(),
        deployedByName,
        v.deployedAt(),
        v.changeSummary() == null ? null : v.changeSummary().value());
  }
}
