package com.yourplatform.core.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.infrastructure.http.HttpProbeService;
import com.yourplatform.core.infrastructure.kafka.events.DomainEvent;
import com.yourplatform.core.infrastructure.security.EncryptionService;
import com.yourplatform.core.infrastructure.security.HmacSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Background listener on the internal domain-events topic (see
 * {@link com.yourplatform.core.infrastructure.kafka.KafkaProducerService}).
 * For every subscription matching the event's type and scope, delivers a
 * signed POST request and records the outcome in webhook_delivery_logs.
 * Not exposed as an HTTP endpoint (UC-68 background mechanism).
 */
@Component
@RequiredArgsConstructor
public class WebhookDispatcher {

    private static final int MAX_ATTEMPTS = 3;

    private final WebhookRepository webhookRepository;
    private final WebhookDeliveryLogRepository webhookDeliveryLogRepository;
    private final HttpProbeService httpProbeService;
    private final EncryptionService encryptionService;
    private final HmacSigner hmacSigner;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${platform.kafka.domain-events-topic:platform.domain-events}",
            groupId = "webhook-dispatcher")
    @Transactional
    public void onDomainEvent(String rawPayload) {
        try {
            // Step 1: deserialize the generic event envelope
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(rawPayload, Map.class);
            String eventType = (String) event.get("eventType");
            String environmentId = String.valueOf(event.get("environmentId"));

            // Step 2: find every active subscription matching this event type in this environment
            List<WebhookSubscriptionEntity> subscriptions = webhookRepository.findActiveMatchingEventType(environmentId, eventType);

            // Step 3: deliver to each subscription independently, with bounded retry
            for (WebhookSubscriptionEntity subscription : subscriptions) {
                deliverWithRetry(subscription, eventType, rawPayload);
            }
        } catch (Exception ex) {
            // Step 4: malformed events must never crash the listener container
            org.slf4j.LoggerFactory.getLogger(WebhookDispatcher.class).error("Failed to process domain event for webhook dispatch", ex);
        }
    }

    private void deliverWithRetry(WebhookSubscriptionEntity subscription, String eventType, String payload) {
        // Step 1: sign the payload using the subscription's decrypted secret
        String secret = encryptionService.decrypt(subscription.getSecretEncrypted());
        String signature = hmacSigner.sign(payload, secret);

        boolean delivered = false;
        String lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS && !delivered; attempt++) {
            HttpProbeService.ProbeResult result = httpProbeService.postJson(subscription.getTargetUrl(), payload,
                    Map.of("X-Webhook-Signature", signature, "X-Webhook-Event", eventType), Duration.ofSeconds(10));
            delivered = result.success();
            lastError = result.errorMessage();

            // Step 2: log every attempt for later troubleshooting
            WebhookDeliveryLogEntity log = new WebhookDeliveryLogEntity();
            log.setWebhookSubscriptionId(subscription.getId());
            log.setEventType(eventType);
            log.setPayload(payload);
            log.setResponseStatus(result.statusCode());
            log.setSuccess(result.success());
            log.setAttemptedAt(OffsetDateTime.now());
            log.setErrorMessage(result.errorMessage());
            webhookDeliveryLogRepository.save(log);
        }
    }
}
