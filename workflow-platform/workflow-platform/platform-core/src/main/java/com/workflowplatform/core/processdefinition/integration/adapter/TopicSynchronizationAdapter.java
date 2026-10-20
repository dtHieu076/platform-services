package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.integration.BpmnParserPort;
import com.workflowplatform.core.processdefinition.integration.ProcessTopicPort;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Sync quan hệ (process definition version → service task → topic).
 *
 * <p>Với mỗi {@link BpmnParserPort.ParsedServiceTask} trong BPMN:
 *
 * <ol>
 *   <li>Tìm topic theo {@code (environmentId, topicName)} trong bảng {@code topics}.
 *   <li>Nếu chưa có → tạo mới với status {@code active} để admin có thể cấu hình retry policy sau.
 *       Ghi log {@code topic_auto_created} để trace nguồn gốc.
 *   <li>Ghi 1 row vào {@code process_topic_references} (unique theo {@code (version_id,
 *       element_id)}).
 * </ol>
 *
 * <p>Output được dùng bởi {@code ProcessDefinitionDeploymentServiceImpl} để build map {@code
 * topicName → topicId} và gọi {@code ServiceTopicGrantPort.grantAll}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TopicSynchronizationAdapter implements ProcessTopicPort {

  private final TopicRepository topicRepository;
  private final ProcessTopicReferenceRepository referenceRepository;

  @Override
  public List<ProcessTopicReference> synchronize(
      UUID environmentId,
      UUID processDefinitionId,
      UUID processDefinitionVersionId,
      List<BpmnParserPort.ParsedServiceTask> serviceTasks,
      Instant createdAt) {

    if (serviceTasks == null || serviceTasks.isEmpty()) {
      return List.of();
    }

    List<ProcessTopicReference> result = new ArrayList<>(serviceTasks.size());

    for (BpmnParserPort.ParsedServiceTask task : serviceTasks) {
      String topicName = task.topicName();
      if (topicName == null || topicName.isBlank()) {
        // Parser đảm bảo mọi service task có topic name; nếu không thì invariant đã vỡ.
        throw new IllegalStateException(
            "Service task '"
                + task.elementId()
                + "' has no topic name — BPMN parser invariant broken");
      }

      TopicEntity topic =
          topicRepository
              .findByEnvironmentIdAndName(environmentId, topicName)
              .orElseGet(() -> createTopic(environmentId, topicName, createdAt));

      topicRepository.flush();

      ProcessTopicReferenceEntity ref =
          ProcessTopicReferenceEntity.create(
              processDefinitionId,
              processDefinitionVersionId,
              topic.getId(),
              task.elementId(),
              task.elementName());
      referenceRepository.save(ref);

      result.add(
          new ProcessTopicReference(
              topic.getId(), topic.getName(), task.elementId(), task.elementName()));
    }

    log.info(
        "topic_references_synchronized environmentId={} processDefinitionVersionId={}"
            + " serviceTasks={} uniqueTopics={}",
        environmentId,
        processDefinitionVersionId,
        result.size(),
        result.stream().map(ProcessTopicReference::topicName).distinct().count());

    return List.copyOf(result);
  }

  private TopicEntity createTopic(UUID environmentId, String topicName, Instant createdAt) {
    log.info(
        "topic_auto_created environmentId={} name={} source=bpmn_deploy", environmentId, topicName);

    TopicEntity entity =
        TopicEntity.create(
            environmentId, topicName, "Auto-created during BPMN deployment", null, createdAt);

    return topicRepository.saveAndFlush(entity);
  }
}
