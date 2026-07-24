package com.workflowplatform.core.topic;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.topic.dto.TopicResponse;
import com.workflowplatform.core.topic.dto.UpdateTopicConfigRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for managing task definition topics.
 */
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
    public PageResponse<TopicResponse> list(String environment, Integer page, Integer pageSize, String search,
            UUID ownerTeamId) {
        // Step 1: Resolve targeted environment context
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Fetch the paginated and mapped topic responses
        var pageResult = topicRepository.searchTopics(environmentId, search, ownerTeamId,
                PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, topicRepository::toResponse);
    }

    @Override
    @Transactional
    public TopicResponse updateConfig(String environment, UUID id, UpdateTopicConfigRequest request) {
        // Step 1: Resolve environment, load target topic entity and verify permissions
        UUID environmentId = environmentResolver.resolve(environment);
        TopicEntity topic = topicRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Topic not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, topic.getOwnerTeamId());

        // Step 2: Validate the backoff strategy requirements
        if ("exponential".equals(request.getRetryBackoffStrategy()) && request.getRetryBackoffMultiplier() == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "retry_backoff_multiplier is required for exponential strategy");
        }

        // Step 3: Upsert the topic config mapping entity using Instant.now()
        TopicConfigEntity config = topicConfigRepository.findByTopicId(id).orElseGet(TopicConfigEntity::new);
        config.setTopicId(id);
        config.setLockTimeoutMs(request.getLockTimeoutMs());
        config.setRetryMaxCount(request.getRetryMaxCount());
        config.setRetryBackoffStrategy(request.getRetryBackoffStrategy());
        config.setRetryInitialIntervalMs(request.getRetryInitialIntervalMs());
        config.setRetryBackoffMultiplier(request.getRetryBackoffMultiplier());
        config.setRetryMaxIntervalMs(request.getRetryMaxIntervalMs());
        config.setUpdatedBy(currentUser.getId());
        config.setUpdatedAt(Instant.now());
        topicConfigRepository.save(config);

        // Step 4: Write metadata update to system audit trail
        auditLogWriter.write(environmentId, "topic.config_update", "topic", id.toString(), topic.getName(),
                null, Map.of("lockTimeoutMs", request.getLockTimeoutMs(), "retryMaxCount", request.getRetryMaxCount()),
                null);

        return topicRepository.toResponse(topicRepository.findByIdAndEnvironmentId(id, environmentId).orElseThrow());
    }
}