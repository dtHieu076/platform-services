package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.util.List;

public record ValidateBpmnResponse(
        boolean valid,
        String bpmnProcessId,
        List<String> errors,
        List<String> warnings
) {}