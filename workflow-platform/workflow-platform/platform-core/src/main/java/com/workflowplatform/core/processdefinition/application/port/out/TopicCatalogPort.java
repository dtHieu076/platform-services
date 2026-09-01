package com.workflowplatform.core.processdefinition.application.port.out;

public interface TopicCatalogPort {
    java.util.List<com.workflowplatform.core.processdefinition.application.view.ReferencedTopicView> referencedTopics(java.util.UUID processDefinitionId);
}
