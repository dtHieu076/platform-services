package com.workflowplatform.core.processdefinition.application.view;

import java.util.List;

public record ValidateBpmnView(
        boolean valid,
        String bpmnProcessId,
        List<String> errors,
        List<String> warnings,
        List<BpmnServiceTaskView> serviceTasks
) {

    public ValidateBpmnView {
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

    public static ValidateBpmnView success(
            String bpmnProcessId,
            List<String> warnings,
            List<BpmnServiceTaskView> serviceTasks
    ) {
        return new ValidateBpmnView(
                true,
                bpmnProcessId,
                List.of(),
                warnings,
                serviceTasks
        );
    }

    public static ValidateBpmnView failure(
            String bpmnProcessId,
            List<String> errors,
            List<String> warnings
    ) {
        return new ValidateBpmnView(
                false,
                bpmnProcessId,
                errors,
                warnings,
                List.of()
        );
    }
}