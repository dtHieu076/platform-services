package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.TopicCatalogPort;
import com.workflowplatform.core.processdefinition.application.view.ReferencedTopicView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class TopicCatalogAdapter implements TopicCatalogPort {
  public List<ReferencedTopicView> referencedTopics(UUID processDefinitionId) {
    return List.of();
  }
}
