package com.workflowplatform.core.outboundwebhook.client;

import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookFailureClass;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class OutboundWebhookHttpClient {

  private static final int MAX_RESPONSE_PREVIEW_LENGTH = 2_000;

  private final RestTemplateBuilder restTemplateBuilder;

  public DeliveryResult deliver(DeliveryRequest request) {
    long startedAt = System.nanoTime();

    try {
      RestTemplate restTemplate =
          restTemplateBuilder
              .setConnectTimeout(Duration.ofMillis(Math.min(request.timeoutMs(), 5_000)))
              .setReadTimeout(Duration.ofMillis(request.timeoutMs()))
              .build();

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("X-Webhook-Signature", "sha256=" + request.signature());
      headers.set("X-Webhook-Timestamp", Long.toString(request.timestamp()));
      headers.set("X-Webhook-Version", request.webhookVersion());
      headers.set("X-Webhook-Delivery", request.deliveryId());
      headers.set("X-Webhook-Event", request.eventType());

      ResponseEntity<String> response =
          restTemplate.exchange(
              request.url(),
              HttpMethod.POST,
              new HttpEntity<>(request.body(), headers),
              String.class);

      return DeliveryResult.success(
          response.getStatusCode().value(), elapsedMillis(startedAt), truncate(response.getBody()));
    } catch (HttpStatusCodeException exception) {
      return DeliveryResult.httpFailure(
          exception.getStatusCode().value(),
          elapsedMillis(startedAt),
          truncate(exception.getResponseBodyAsString()));
    } catch (ResourceAccessException exception) {
      return DeliveryResult.transportFailure(elapsedMillis(startedAt), exception.getMessage());
    } catch (RuntimeException exception) {
      return DeliveryResult.internalFailure(
          elapsedMillis(startedAt),
          exception.getClass().getSimpleName() + ": " + exception.getMessage());
    }
  }

  private static long elapsedMillis(long startedAt) {
    return (System.nanoTime() - startedAt) / 1_000_000;
  }

  private static String truncate(String value) {
    if (value == null) {
      return null;
    }

    return value.substring(0, Math.min(value.length(), MAX_RESPONSE_PREVIEW_LENGTH));
  }

  public record DeliveryRequest(
      String url,
      String body,
      String signature,
      long timestamp,
      int timeoutMs,
      String deliveryId,
      String eventType,
      String webhookVersion) {}

  public record DeliveryResult(
      boolean success,
      Integer httpStatus,
      long latencyMs,
      String responseBodyPreview,
      String errorMessage,
      OutboundWebhookFailureClass failureClass) {

    public static DeliveryResult success(
        int httpStatus, long latencyMs, String responseBodyPreview) {
      return new DeliveryResult(true, httpStatus, latencyMs, responseBodyPreview, null, null);
    }

    public static DeliveryResult httpFailure(
        int httpStatus, long latencyMs, String responseBodyPreview) {
      return new DeliveryResult(
          false,
          httpStatus,
          latencyMs,
          responseBodyPreview,
          "HTTP_" + httpStatus,
          OutboundWebhookFailureClass.classify(httpStatus, null));
    }

    public static DeliveryResult transportFailure(long latencyMs, String errorMessage) {
      return new DeliveryResult(
          false,
          null,
          latencyMs,
          null,
          errorMessage,
          OutboundWebhookFailureClass.classify(null, errorMessage));
    }

    public static DeliveryResult internalFailure(long latencyMs, String errorMessage) {
      return new DeliveryResult(
          false, null, latencyMs, null, errorMessage, OutboundWebhookFailureClass.CONFIGURATION);
    }
  }
}
