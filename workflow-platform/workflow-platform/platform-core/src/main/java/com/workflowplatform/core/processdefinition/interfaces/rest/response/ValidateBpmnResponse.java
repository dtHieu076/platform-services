package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.util.List;

public record ValidateBpmnResponse(
        boolean valid,
        String bpmnProcessId,
        List<String> errors,
        List<String> warnings,
        List<BpmnServiceTaskResponse> serviceTasks
        ) {

    public ValidateBpmnResponse {
        errors = errors == null
                ? List.of()
                : List.copyOf(errors);

        warnings = warnings == null
                ? List.of()
                : List.copyOf(warnings);

        serviceTasks = serviceTasks == null
                ? List.of()
                : List.copyOf(serviceTasks);
    }
}
