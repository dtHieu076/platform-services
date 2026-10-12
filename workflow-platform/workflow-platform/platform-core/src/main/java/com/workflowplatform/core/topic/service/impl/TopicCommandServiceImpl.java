package com.workflowplatform.core.topic.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.topic.dto.request.UpdateTopicConfigRequest;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import com.workflowplatform.core.topic.entity.TopicConfigEntity;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.integration.TopicAuditPort;
import com.workflowplatform.core.topic.mapper.TopicMapper;
import com.workflowplatform.core.topic.policy.TopicReadScopePolicy;
import com.workflowplatform.core.topic.repository.TopicConfigRepository;
import com.workflowplatform.core.topic.repository.TopicRepository;
import com.workflowplatform.core.topic.service.TopicCommandService;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TopicCommandServiceImpl implements TopicCommandService {

  private final TopicRepository topics;
  private final TopicConfigRepository configs;
  private final TopicReadScopePolicy scopePolicy;
  private final TopicAuditPort audit;
  private final ClockPort clock;

  @Override
  public TopicDetailResponse updateConfig(
      UUID environmentId, UUID topicId, UpdateTopicConfigRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(topicId, "topicId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateWritable(actor.isPlatformAdmin(), actor.teamScopeIds());

    TopicEntity topic =
        topics
            .findByIdAndEnvironmentId(topicId, environmentId)
            .orElseThrow(() -> BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "Topic not found"));

    // Load config hoặc tạo default nếu chưa có
    TopicConfigEntity config =
        configs.findByTopicId(topicId).orElseGet(() -> TopicConfigEntity.createDefault(topicId));

    Map<String, Object> beforeState = snapshotConfig(config);
    Instant now = clock.now();

    // Entity tự validate + update (throw nếu vi phạm invariant)
    config.updateRetryPolicy(
        request.maxRetryCount(),
        request.retryBackoffMillis(),
        request.retryTimeoutMillis(),
        actor.id(),
        now);
    TopicConfigEntity savedConfig = configs.save(config);

    // Audit
    Map<String, Object> afterState = snapshotConfig(savedConfig);

    audit.recordConfigUpdated(
        environmentId, topicId, beforeState, afterState, request.reason(), actor.id());

    return TopicMapper.toDetail(topic, savedConfig);
  }

  private Map<String, Object> snapshotConfig(TopicConfigEntity config) {
    Map<String, Object> map = new HashMap<>();
    map.put("id", config.getId());
    map.put("topicId", config.getTopicId());
    map.put("maxRetryCount", config.getMaxRetryCount());
    map.put("retryBackoffMillis", config.getRetryBackoffMillis());
    map.put("retryTimeoutMillis", config.getRetryTimeoutMillis());
    return map;
  }
}
