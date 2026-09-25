package com.workflowplatform.core.processdefinition.interfaces.rest.response;

public record BpmnServiceTaskResponse(
        String elementId,
        String elementName,
        String topicName
) {
}