package com.yourplatform.core.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.infrastructure.http.HttpProbeService;
import com.yourplatform.core.infrastructure.security.EncryptionService;
import com.yourplatform.core.infrastructure.security.HmacSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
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
    private final HmacSigner hmacSigner;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${platform.kafka.domain-events-topic:platform.domain-events}", groupId = "webhook-dispatcher")
    @Transactional
    public void onDomainEvent(String rawPayload) {
        try {
            // Step 1: Deserialize the generic incoming domain event map payload
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(rawPayload, Map.class);
            String eventType = (String) event.get("eventType");
            String environmentId = String.valueOf(event.get("environmentId"));

            // Step 2: Fetch the active webhook subscriptions matching the event context
            List<WebhookSubscriptionEntity> subscriptions = webhookRepository.findActiveMatchingEventType(environmentId,
                    eventType);

            // Step 3: Loop and dispatch events to all matched subscribers with retry
            for (WebhookSubscriptionEntity subscription : subscriptions) {
                deliverWithRetry(subscription, eventType, rawPayload);
            }
        } catch (Exception ex) {
            // Step 4: Gracefully handle parsing exceptions without breaking the consumer
            // container
            org.slf4j.LoggerFactory.getLogger(WebhookDispatcher.class)
                    .error("Failed to process domain event for webhook dispatch", ex);
        }
    }

    private void deliverWithRetry(WebhookSubscriptionEntity subscription, String eventType, String payload) {
        // Step 1: Decrypt signature key and compute the outbound HMAC-SHA256 signature
        String secret = encryptionService.decrypt(subscription.getSecretEncrypted());
        String signature = hmacSigner.sign(payload, secret);

        boolean delivered = false;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS && !delivered; attempt++) {
            // Step 2: Execute POST HTTP request sending JSON payload
            HttpProbeService.ProbeResult result = httpProbeService.postJson(subscription.getTargetUrl(), payload,
                    Map.of("X-Webhook-Signature", signature, "X-Webhook-Event", eventType), Duration.ofSeconds(10));
            delivered = result.success();

            // Step 3: Save the dispatch outcome log to database repository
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