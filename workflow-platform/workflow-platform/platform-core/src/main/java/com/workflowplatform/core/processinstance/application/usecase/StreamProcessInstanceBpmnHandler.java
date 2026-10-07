package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.StreamProcessInstanceBpmnUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionBpmnPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceRepositoryPort;
import com.workflowplatform.core.processinstance.application.query.StreamProcessInstanceBpmnQuery;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Objects;

public final class StreamProcessInstanceBpmnHandler implements StreamProcessInstanceBpmnUseCase {

  private final ProcessInstanceRepositoryPort instances;
  private final ProcessDefinitionBpmnPort bpmn;

  public StreamProcessInstanceBpmnHandler(
      ProcessInstanceRepositoryPort instances, ProcessDefinitionBpmnPort bpmn) {
    this.instances = Objects.requireNonNull(instances, "instances");
    this.bpmn = Objects.requireNonNull(bpmn, "bpmn");
  }

  @Override
  public String execute(StreamProcessInstanceBpmnQuery input) {
    Objects.requireNonNull(input, "input");

    ProcessInstance instance =
        instances
            .findByIdAndEnvironment(input.processInstanceId(), input.environmentId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    // Scope check ở mức instance (row-level).
    if (!input.isPlatformAdmin()
        && (input.scopeTeamIds().isEmpty() || instance.processDefinitionId() == null)) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "You do not have access to this instance");
    }

    String xml =
        bpmn.getBpmnXml(
            instance.processDefinitionId().value(), instance.processDefinitionVersion().value());

    if (xml == null || xml.isBlank()) {
      throw BusinessException.of(
          ErrorCode.PROCESS_NOT_FOUND, "BPMN content is not available for this instance version");
    }
    return xml;
  }
}
