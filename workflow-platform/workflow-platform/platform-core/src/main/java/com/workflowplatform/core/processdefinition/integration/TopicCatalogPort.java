package com.workflowplatform.core.processdefinition.integration;

import com.workflowplatform.core.processdefinition.dto.response.ReferencedTopicResponse;
import java.util.List;
import java.util.UUID;

public interface TopicCatalogPort {
  List<ReferencedTopicResponse> referencedTopics(UUID processDefinitionId);
}
