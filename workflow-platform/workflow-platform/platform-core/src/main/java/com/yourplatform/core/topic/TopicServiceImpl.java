package com.yourplatform.core.topic;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.topic.dto.TopicResponse;
import com.yourplatform.core.topic.dto.UpdateTopicConfigRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Implements the topic listing endpoint plus UC-30/UC-31 retry/timeout configuration. */
@Service
@RequiredArgsConstructor
public class TopicServiceImpl implements TopicService {

    private final TopicRepository topicRepository;
    private final TopicConfigRepository topicConfigRepository;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    public PageResponse<TopicResponse> list(String environment, Integer page, Integer pageSize, String search, UUID ownerTeamId) {
        // Step 1: resolve environment
        UUID environmentId = environmentResolver.resolve(environment);
        // Step 2: delegate the actual filtering/enrichment (usage count, config) to the repository projection
        var pageResult = topicRepository.searchTopics(environmentId, search, ownerTeamId, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, topicRepository::toResponse);
    }

    @Override
    @Transactional
    public TopicResponse updateConfig(String environment, UUID id, UpdateTopicConfigRequest request) {
        // Step 1: resolve environment, load topic and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        TopicEntity topic = topicRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.VALIDATION_ERROR, "Topic not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, topic.getOwnerTeamId());

        // Step 2: validate exponential backoff requires a multiplier
        if ("exponential".equals(request.getRetryBackoffStrategy()) && request.getRetryBackoffMultiplier() == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "retry_backoff_multiplier is required for exponential strategy");
        }

        // Step 3: upsert topic_configs (only affects jobs activated after this point)
        TopicConfigEntity config = topicConfigRepository.findByTopicId(id).orElseGet(TopicConfigEntity::new);
        config.setTopicId(id);
        config.setLockTimeoutMs(request.getLockTimeoutMs());
        config.setRetryMaxCount(request.getRetryMaxCount());
        config.setRetryBackoffStrategy(request.getRetryBackoffStrategy());
        config.setRetryInitialIntervalMs(request.getRetryInitialIntervalMs());
        config.setRetryBackoffMultiplier(request.getRetryBackoffMultiplier());
        config.setRetryMaxIntervalMs(request.getRetryMaxIntervalMs());
        config.setUpdatedBy(currentUser.getId());
        config.setUpdatedAt(OffsetDateTime.now());
        topicConfigRepository.save(config);

        // Step 4: audit log
        auditLogWriter.write(environmentId, "topic.config_update", "topic", id.toString(), topic.getName(),
            null, Map.of("lockTimeoutMs", request.getLockTimeoutMs(), "retryMaxCount", request.getRetryMaxCount()), null);

        return topicRepository.toResponse(topicRepository.findByIdAndEnvironmentId(id, environmentId).orElseThrow());
    }
}
