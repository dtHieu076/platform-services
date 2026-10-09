package com.workflowplatform.core.processdefinition.interfaces.rest.mapper;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.ValidateBpmnRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BpmnValidationRestMapper {

  public ValidateBpmnCommand toCommand(ValidateBpmnRequest request, UUID actorId) {
    return new ValidateBpmnCommand(request.bpmnContent(), request.fileName(), actorId);
  }
}
