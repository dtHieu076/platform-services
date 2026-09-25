package com.workflowplatform.core.processdefinition.interfaces.rest.mapper;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.ValidateBpmnRequest;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ValidateBpmnResponse;
import java.util.UUID;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.BpmnServiceTaskResponse;
import java.util.List;

public final class BpmnValidationRestMapper {

    public ValidateBpmnCommand toCommand(ValidateBpmnRequest request, UUID actorId) {
        return new ValidateBpmnCommand(request.bpmnContent(), request.fileName(), actorId);
    }

    public ValidateBpmnResponse toResponse(
        ValidateBpmnView view
) {
    List<BpmnServiceTaskResponse> serviceTasks =
            view.serviceTasks()
                    .stream()
                    .map(task ->
                            new BpmnServiceTaskResponse(
                                    task.elementId(),
                                    task.elementName(),
                                    task.topicName()
                            )
                    )
                    .toList();

    return new ValidateBpmnResponse(
            view.valid(),
            view.bpmnProcessId(),
            view.errors(),
            view.warnings(),
            serviceTasks
    );
}
}