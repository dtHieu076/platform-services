package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.dto.response.ReferencedTopicResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.integration.TopicCatalogPort;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TopicCatalogAdapter implements TopicCatalogPort {

  private final ProcessTopicReferenceRepository references;
  private final TopicRepository topics;

  @Override
  public List<ReferencedTopicResponse> referencedTopics(UUID processDefinitionId) {
    if (processDefinitionId == null) return List.of();

    List<ProcessTopicReferenceEntity> refs =
        references.findByProcessDefinitionIdOrderByCreatedAtAsc(processDefinitionId);
    if (refs.isEmpty()) return List.of();

    Map<UUID, TopicAccum> byTopic = new LinkedHashMap<>();
    for (ProcessTopicReferenceEntity r : refs) {
      byTopic.computeIfAbsent(r.getTopicId(), k -> new TopicAccum(k, r.getCreatedAt())).touch(r);
    }

    List<UUID> topicIds = new ArrayList<>(byTopic.keySet());
    Map<UUID, String> topicNameById = new LinkedHashMap<>();
    for (TopicEntity t : topics.findAllById(topicIds)) {
      topicNameById.put(t.getId(), t.getName());
    }

    List<ReferencedTopicResponse> out = new ArrayList<>(byTopic.size());
    for (TopicAccum acc : byTopic.values()) {
      // serviceCount/onlineServiceCount không query được cross-module trong adapter này.
      // Trả 0 — FE sẽ dùng API riêng để lookup service count nếu cần.
      out.add(
          new ReferencedTopicResponse(
              acc.topicId,
              topicNameById.getOrDefault(acc.topicId, "unknown"),
              0,
              0,
              acc.firstSeenAt));
    }
    return List.copyOf(out);
  }

  private static final class TopicAccum {
    final UUID topicId;
    final java.time.Instant firstSeenAt;
    int count;

    TopicAccum(UUID topicId, java.time.Instant firstSeenAt) {
      this.topicId = topicId;
      this.firstSeenAt = firstSeenAt;
    }

    void touch(ProcessTopicReferenceEntity r) {
      count++;
    }
  }
}
