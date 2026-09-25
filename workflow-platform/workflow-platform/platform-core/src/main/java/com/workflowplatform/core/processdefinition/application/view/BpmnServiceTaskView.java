package com.workflowplatform.core.processdefinition.application.view;

public record BpmnServiceTaskView(
        String elementId,
        String elementName,
        String topicName
) {
}