package com.yourplatform.core.webhook;

import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.EncryptionService;
import com.yourplatform.core.infrastructure.security.SecureTokenGenerator;
import com.yourplatform.core.webhook.dto.CreateWebhookRequest;
import com.yourplatform.core.webhook.dto.WebhookResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Implements UC-68 subscription management. The signing secret is stored
 * encrypted (two-way, via {@link EncryptionService}) rather than hashed,
 * since {@link com.yourplatform.core.webhook.WebhookDispatcher} needs the
 * plain value back to compute the HMAC signature on outbound deliveries.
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
        // Step 1: resolve environment and generate a fresh signing secret
        UUID environmentId = environmentResolver.resolve(environment);
        var currentUser = authContextService.requireCurrentUser();
        String secret = secureTokenGenerator.generateRandomToken(SECRET_LENGTH);

        // Step 2: persist, encrypting the secret at rest via the shared EncryptionService
        WebhookSubscriptionEntity entity = new WebhookSubscriptionEntity();
        entity.setEnvironmentId(environmentId);
        entity.setTargetUrl(request.getTargetUrl());
        entity.setEventTypes(String.join(",", request.getEventTypes()));
        entity.setSecretEncrypted(encryptionService.encrypt(secret));
        entity.setScopeProcessDefinitionId(request.getScopeProcessDefinitionId());
        entity.setCreatedBy(currentUser.getId());
        entity.setActive(true);
        entity = webhookRepository.save(entity);

        return toResponse(entity);
    }

    @Override
    public PageResponse<WebhookResponse> list(String environment, Integer page, Integer pageSize) {
        // Step 1: resolve environment and query active subscriptions
        UUID environmentId = environmentResolver.resolve(environment);
        var pageResult = webhookRepository.findByEnvironmentId(environmentId, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    @Transactional
    public void delete(String environment, UUID id) {
        // Step 1: resolve environment and load the subscription
        UUID environmentId = environmentResolver.resolve(environment);
        WebhookSubscriptionEntity entity = webhookRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Webhook subscription not found"));

        // Step 2: deactivate rather than hard-delete, preserving delivery log FK integrity
        entity.setActive(false);
        webhookRepository.save(entity);
    }

    private WebhookResponse toResponse(WebhookSubscriptionEntity entity) {
        WebhookResponse dto = new WebhookResponse();
        dto.setId(entity.getId());
        dto.setTargetUrl(entity.getTargetUrl());
        dto.setEventTypes(java.util.Arrays.asList(entity.getEventTypes().split(",")));
        dto.setActive(entity.getActive());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
