package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.TopicLookupPort;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TopicLookupAdapter implements TopicLookupPort {

  private final TopicRepository topics;

  @Override
  public String topicName(UUID topicId) {
    if (topicId == null) {
      return null;
    }
    // Module topic đã refactor — tra trực tiếp qua TopicRepository.
    // Lưu ý: nếu cần scope theo environment, phải inject thêm EnvironmentResolver
    // và dùng findByIdAndEnvironmentId(topicId, environmentId).
    return topics.findById(topicId).map(topic -> topic.getName()).orElse(null);
  }
}
