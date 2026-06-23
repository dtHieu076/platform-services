package com.reportplatform.core.job.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.job.dto.DeliveryPreference;
import com.reportplatform.core.job.entity.ReportJobEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public void sendWebhook(ReportJobEntity job) {
        if (job.getDeliveryPreference() == null) {
            return;
        }

        try {
            DeliveryPreference preference = objectMapper.readValue(job.getDeliveryPreference(), DeliveryPreference.class);
            String webhookUrl = preference.getWebhookUrl();

            if (webhookUrl == null || webhookUrl.isBlank()) {
                return;
            }

            Map<String, Object> payload = new HashMap<>();
            payload.put("jobId", job.getId().toString());
            payload.put("status", job.getStatus().name());
            payload.put("completedAt", job.getCompletedAt() != null ? job.getCompletedAt().toString() : null);

            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(15))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() >= 300) {
                            log.warn("Webhook delivered with non-success status code {} for job {}", response.statusCode(), job.getId());
                        } else {
                            log.info("Webhook successfully dispatched to {} for job {}", webhookUrl, job.getId());
                        }
                    })
                    .exceptionally(ex -> {
                        log.error("Failed async webhook delivery to {} for job {}", webhookUrl, job.getId(), ex);
                        return null;
                    });

        } catch (Exception e) {
            log.error("Failed to parse delivery preferences or dispatch webhook for job {}", job.getId(), e);
        }
    }
}
