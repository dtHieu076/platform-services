package com.workflowplatform.core.processdefinition.interfaces.rest.mapper;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.ValidateBpmnRequest;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ValidateBpmnResponse;
import java.util.UUID;

public final class BpmnValidationRestMapper {

    public ValidateBpmnCommand toCommand(ValidateBpmnRequest request, UUID actorId) {
        return new ValidateBpmnCommand(request.bpmnContent(), request.fileName(), actorId);
    }

    public ValidateBpmnResponse toResponse(ValidateBpmnView view) {
        return new ValidateBpmnResponse(view.valid(), view.bpmnProcessId(), view.errors(), view.warnings());
    }
}