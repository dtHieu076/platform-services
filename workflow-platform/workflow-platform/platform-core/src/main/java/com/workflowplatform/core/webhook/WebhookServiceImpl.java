package com.workflowplatform.core.webhook;

import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.EncryptionService;
import com.workflowplatform.core.infrastructure.security.SecureTokenGenerator;
import com.workflowplatform.core.webhook.dto.CreateWebhookRequest;
import com.workflowplatform.core.webhook.dto.WebhookResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service implementation for managing webhook subscription lifecycles.
 */
@Service
@RequiredArgsConstructor
public class WebhookServiceImpl implements WebhookService {

    private static final int SECRET_LENGTH = 32;

    private final WebhookRepository webhookRepository;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final SecureTokenGenerator secureTokenGenerator;
    private final EncryptionService encryptionService;

    @Override
    @Transactional
    public WebhookResponse create(String environment, CreateWebhookRequest request) {
        // Step 1: Resolve targeted environment context and fetch active user ID
        UUID environmentId = environmentResolver.resolve(environment);
        var currentUser = authContextService.requireCurrentUser();

        // Step 2: Generate a fresh signing token using secure token generator
        String secret = secureTokenGenerator.generateRandomToken(SECRET_LENGTH);

        // Step 3: Populate and save the webhook subscription entity encrypting the
        // secret
        WebhookSubscriptionEntity entity = new WebhookSubscriptionEntity();
        entity.setEnvironmentId(environmentId);
        entity.setTargetUrl(request.getTargetUrl());
        entity.setEventTypes(request.getEventTypes());
        entity.setSecretEncrypted(encryptionService.encrypt(secret));
        entity.setScopeProcessDefinitionId(request.getScopeProcessDefinitionId());
        entity.setCreatedBy(currentUser.getId());
        entity.setActive(true);
        entity = webhookRepository.save(entity);

        // Step 4: Map and return the mapped response DTO
        return toResponse(entity);
    }

    @Override
    public PageResponse<WebhookResponse> list(String environment, Integer page, Integer pageSize) {
        // Step 1: Resolve targeted environment context UUID
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Fetch paginated subscriptions matching the resolved environment ID
        var pageResult = webhookRepository.findByEnvironmentId(environmentId, PageRequest.of(page - 1, pageSize));

        // Step 3: Map paginated database entities to response DTOs
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    @Transactional
    public void delete(String environment, UUID id) {
        // Step 1: Resolve targeted environment context UUID
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Load targeted entity from database or throw validation exception if
        // not found
        WebhookSubscriptionEntity entity = webhookRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Webhook subscription not found"));

        // Step 3: Apply active status update to soft-delete
        entity.setActive(false);
        webhookRepository.save(entity);
    }

    private WebhookResponse toResponse(WebhookSubscriptionEntity entity) {
        // Step 1: Map fields from database entity directly to response DTO
        WebhookResponse dto = new WebhookResponse();
        dto.setId(entity.getId());
        dto.setTargetUrl(entity.getTargetUrl());
        dto.setEventTypes(entity.getEventTypes());
        dto.setActive(entity.isActive());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}