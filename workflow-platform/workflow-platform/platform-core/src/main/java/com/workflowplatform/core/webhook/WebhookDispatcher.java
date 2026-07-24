package com.workflowplatform.core.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.infrastructure.http.HttpProbeService;
import com.workflowplatform.core.infrastructure.security.EncryptionService;
import com.workflowplatform.core.infrastructure.security.HmacSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Background consumer responsible for dispatching fired events to subscribed
 * webhooks.
 */
@Component
@RequiredArgsConstructor
public class WebhookDispatcher {

    private static final int MAX_ATTEMPTS = 3;

    private final WebhookRepository webhookRepository;
    private final WebhookDeliveryLogRepository webhookDeliveryLogRepository;
    private final HttpProbeService httpProbeService;
    private final EncryptionService encryptionService;
    private final HmacSigner hmacSigner; // Sửa lỗi viết hoa ở đây
    private final ObjectMapper objectMapper;

    @EventListener
    @Async
    @Transactional
    public void onDomainEvent(com.workflowplatform.core.common.event.DomainEvent event) {
        try {
            String rawPayload = objectMapper.writeValueAsString(event);
            String eventType = event.getEventType();
            String environmentId = event.getEnvironmentId().toString();

            List<WebhookSubscriptionEntity> subscriptions = webhookRepository.findActiveMatchingEventType(environmentId,
                    eventType);

            for (WebhookSubscriptionEntity subscription : subscriptions) {
                deliverWithRetry(subscription, eventType, rawPayload);
            }
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(WebhookDispatcher.class)
                    .error("Failed to process domain event for webhook dispatch", ex);
        }
    }

    private void deliverWithRetry(WebhookSubscriptionEntity subscription, String eventType, String payload) {
        String secret = encryptionService.decrypt(subscription.getSecretEncrypted());
        String signature = hmacSigner.sign(payload, secret); // Sửa lỗi viết hoa ở đây

        boolean delivered = false;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS && !delivered; attempt++) {
            HttpProbeService.ProbeResult result = httpProbeService.postJson(subscription.getTargetUrl(), payload,
                    Map.of("X-Webhook-Signature", signature, "X-Webhook-Event", eventType), Duration.ofSeconds(10));
            delivered = result.success();

            WebhookDeliveryLogEntity log = new WebhookDeliveryLogEntity();
            log.setWebhookSubscriptionId(subscription.getId());
            log.setEventType(eventType);
            log.setPayload(payload);
            log.setHttpStatus(result.statusCode());
            log.setSuccess(result.success());
            log.setAttemptNumber(attempt);
            log.setErrorMessage(result.errorMessage());
            log.setDeliveredAt(Instant.now());
            webhookDeliveryLogRepository.save(log);
        }
    }
}
