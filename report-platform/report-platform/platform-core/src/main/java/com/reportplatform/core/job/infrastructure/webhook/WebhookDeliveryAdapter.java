package com.reportplatform.core.job.infrastructure.webhook;

import com.reportplatform.core.consumer.application.port.in.GetConsumerUseCase;
import com.reportplatform.core.consumer.application.query.GetConsumerQuery;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.job.application.port.out.WebhookDeliveryPort;
import com.reportplatform.core.job.domain.model.JobId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature adapter (đọc consumer webhook URL) + gọi HTTP.
 * Best-effort: fail webhook KHÔNG làm fail job.
 *
 * <p>NOTE (TODO): thêm header X-Signature = HMAC-SHA256(webhookSecret, body).
 */
public final class WebhookDeliveryAdapter implements WebhookDeliveryPort {

    private static final Logger log = LoggerFactory.getLogger(WebhookDeliveryAdapter.class);

    private final GetConsumerUseCase getConsumerUseCase;
    private final HttpClient httpClient;

    public WebhookDeliveryAdapter(GetConsumerUseCase getConsumerUseCase, HttpClient httpClient) {
        this.getConsumerUseCase = Objects.requireNonNull(getConsumerUseCase);
        this.httpClient = Objects.requireNonNull(httpClient);
    }

    @Override
    public void notifyCompleted(UUID consumerId, JobId jobId, String downloadUrl) {
        post(consumerId, """
                {"event":"job.completed","jobId":"%s","downloadUrl":"%s"}"""
                .formatted(jobId.value(), downloadUrl));
    }

    @Override
    public void notifyFailed(UUID consumerId, JobId jobId, String failureReason) {
        post(consumerId, """
                {"event":"job.failed","jobId":"%s","reason":"%s"}"""
                .formatted(jobId.value(), escape(failureReason)));
    }

    private void post(UUID consumerId, String body) {
        Optional<String> webhookUrl = resolveWebhookUrl(consumerId);
        if (webhookUrl.isEmpty()) {
            log.debug("Consumer {} has no webhookUrl; skip notification", consumerId);
            return;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl.get()))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 300) {
                log.warn("Webhook to consumer {} returned {}", consumerId, resp.statusCode());
            }
        } catch (Exception ex) {
            log.warn("Webhook delivery to consumer {} failed: {}", consumerId, ex.getMessage());
        }
    }

    private Optional<String> resolveWebhookUrl(UUID consumerId) {
        try {
            ConsumerView v = getConsumerUseCase.execute(new GetConsumerQuery(consumerId));
            return Optional.ofNullable(v.webhookUrl());
        } catch (RuntimeException ex) {
            log.warn("Cannot resolve consumer {} for webhook: {}", consumerId, ex.getMessage());
            return Optional.empty();
        }
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\"", "\\\"").replace("\n", " ");
    }
}