package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.dto.response.ReferencedTopicResponse;
import com.workflowplatform.core.processdefinition.integration.TopicCatalogPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TopicCatalogAdapter implements TopicCatalogPort {

  @Override
  public List<ReferencedTopicResponse> referencedTopics(UUID processDefinitionId) {
    // Code cũ giữ nguyên — placeholder trả list rỗng
    return List.of();
  }
}
