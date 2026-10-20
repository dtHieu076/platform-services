package com.workflowplatform.core.inboundwebhook.service.impl;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEventEntity;
import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookActionType;
import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookEventStatus;
import com.workflowplatform.core.inboundwebhook.integration.adapter.SignatureVerifierRegistry;
import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.inboundwebhook.integration.port.WebhookMessageTriggerPort;
import com.workflowplatform.core.inboundwebhook.integration.port.WebhookProcessTriggerPort;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEndpointRepository;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEventRepository;
import com.workflowplatform.core.inboundwebhook.service.WebhookInboundService;
import com.workflowplatform.core.inboundwebhook.util.WebhookPayloadMapper;
import com.workflowplatform.core.platform.security.crypto.AesGcmCipher;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.port.RateLimitPort;
import com.workflowplatform.core.shared.result.RateLimitDecision;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pipeline 9 bước xử lý inbound webhook.
 *
 * <p>Request bị reject ở bất kỳ bước nào vẫn phải log vào webhook_events với status tương ứng
 * (nguyên tắc Zero silent failure).
 *
 * <p>Sử dụng propagation REQUIRES_NEW để đảm bảo event log được lưu ngay cả khi transaction cha
 * rollback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookInboundServiceImpl implements WebhookInboundService {

  private static final int MAX_BODY_BYTES = 1024 * 1024; // 1MB

  private final WebhookEndpointRepository endpoints;
  private final WebhookEventRepository events;
  private final SignatureVerifierRegistry verifierRegistry;
  private final WebhookProcessTriggerPort processTrigger;
  private final WebhookMessageTriggerPort messageTrigger;
  private final WebhookPayloadMapper payloadMapper;
  private final AesGcmCipher cipher;
  private final RateLimitPort rateLimit;
  private final ClockPort clock;

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public InboundWebhookResult receive(InboundWebhookRequest request) {

    Instant receivedAt = clock.now();
    long startNanos = System.nanoTime();

    // 1. Resolve endpoint theo (pathSecret, endpointId)
    Optional<WebhookEndpointEntity> opt =
        endpoints.findByPathSecretAndDeletedAtIsNull(request.pathSecret());

    if (opt.isEmpty() || !opt.get().getId().toString().equals(request.endpointId())) {
      log.warn(
          "webhook_endpoint_not_found endpointId={} secretPrefix={}",
          request.endpointId(),
          safePrefix(request.pathSecret()));
      return InboundWebhookResult.error(404, WebhookEventStatus.PROCESSING_FAILED, "Not found");
    }
    WebhookEndpointEntity endpoint = opt.get();

    // 2. Enabled check
    if (!endpoint.isEnabled()) {
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.REJECTED_DISABLED, // reuse? không, cần status riêng...
          403,
          null,
          "Endpoint disabled",
          Map.of(),
          null);
    }

    // 3. IP allowlist
    if (!isIpAllowed(endpoint, request.sourceIp())) {
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.REJECTED_IP,
          403,
          null,
          "IP not allowed: " + request.sourceIp(),
          Map.of(),
          null);
    }

    // 4. Rate limit
    RateLimitDecision decision =
        rateLimit.evaluate(
            "webhook:" + endpoint.getId(), endpoint.getRateLimitPerMin(), Duration.ofMinutes(1));
    if (!decision.allowed()) {
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.REJECTED_RATE_LIMIT,
          429,
          null,
          "Rate limit exceeded",
          Map.of(),
          null);
    }

    // 5. Body size check
    int bodySize =
        request.rawBody() == null ? 0 : request.rawBody().getBytes(StandardCharsets.UTF_8).length;
    if (bodySize > MAX_BODY_BYTES) {
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.PROCESSING_FAILED,
          413,
          null,
          "Payload too large: " + bodySize,
          Map.of(),
          null);
    }

    String dedupKey = computeDedupKey(request.rawBody(), null);
    if (dedupKey != null
        && events.existsByEndpointIdAndDedupKeyAndStatus(
            endpoint.getId(), dedupKey, WebhookEventStatus.PROCESSED.dbValue())) {
      log.info(
          "webhook_event_dedup_detected endpointId={} dedupKey={}", endpoint.getId(), dedupKey);
      return InboundWebhookResult.ok(WebhookEventStatus.DUPLICATED);
    }

    // 6. Verify signature
    String signatureHeader = endpoint.getSignatureHeader();
    String signatureValue =
        request.headers() == null ? null : request.headers().get(signatureHeader.toLowerCase());

    String plainKey = cipher.decrypt(endpoint.getChecksumKeyEncrypted());
    WebhookEndpointEntity endpointForVerify = withPlainKey(endpoint, plainKey);

    SignatureVerifierPort verifier = verifierRegistry.resolve(endpoint.getProvider());
    boolean valid;
    try {
      valid =
          verifier.verify(endpointForVerify, request.rawBody(), signatureValue, signatureHeader);
    } catch (RuntimeException e) {
      log.warn("signature_verify_threw endpointId={} error={}", endpoint.getId(), e.getMessage());
      valid = false;
    }

    if (!valid) {
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.REJECTED_SIGNATURE,
          401,
          signatureValue,
          "Invalid signature",
          Map.of(),
          null);
    }

    // 8. Map payload
    Map<String, Object> variables;
    try {
      variables = payloadMapper.map(request.rawBody(), endpoint.getPayloadMapping());
    } catch (RuntimeException e) {
      log.warn("payload_map_failed endpointId={} error={}", endpoint.getId(), e.getMessage());
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.PROCESSING_FAILED,
          400,
          signatureValue,
          "Payload mapping failed: " + e.getMessage(),
          Map.of(),
          null);
    }

    // 9. Trigger action
    UUID triggeredInstanceId = null;
    try {
      triggeredInstanceId = triggerAction(endpoint, variables);
    } catch (RuntimeException e) {
      log.error(
          "webhook_trigger_failed endpointId={} actionType={} error={}",
          endpoint.getId(),
          endpoint.getActionType(),
          e.getMessage(),
          e);
      return persistAndRespond(
          endpoint,
          request,
          receivedAt,
          startNanos,
          WebhookEventStatus.PROCESSING_FAILED,
          500,
          signatureValue,
          "Trigger failed: " + e.getMessage(),
          variables,
          null);
    }

    // Success
    return persistAndRespond(
        endpoint,
        request,
        receivedAt,
        startNanos,
        WebhookEventStatus.PROCESSED,
        200,
        signatureValue,
        null,
        variables,
        triggeredInstanceId);
  }

  // ============================================================
  // TRIGGER
  // ============================================================

  private UUID triggerAction(WebhookEndpointEntity endpoint, Map<String, Object> variables) {
    WebhookActionType action = endpoint.actionTypeEnum();

    return switch (action) {
      case START_PROCESS -> {
        var result = processTrigger.startProcess(endpoint.getTargetProcessKey(), variables);
        // Không map ngược Zeebe key → Platform UUID, trả null.
        // (Bảng webhook_events.triggered_instance_id REFERENCES process_instances —
        // process instance chưa đồng bộ vào DB ngay lúc này.)
        yield null;
      }
      case CORRELATE_MESSAGE -> {
        String correlationKey = extractCorrelationKey(variables);
        messageTrigger.correlateMessage(endpoint.getTargetMessageName(), correlationKey, variables);
        yield null;
      }
      case BROADCAST_SIGNAL -> {
        messageTrigger.broadcastSignal(endpoint.getTargetSignalName(), variables);
        yield null;
      }
    };
  }

  private String extractCorrelationKey(Map<String, Object> variables) {
    Object ck = variables.get("correlationKey");
    if (ck != null) {
      return String.valueOf(ck);
    }
    Object bk = variables.get("businessKey");
    if (bk != null) {
      return String.valueOf(bk);
    }
    throw new IllegalArgumentException("Missing correlationKey / businessKey variable");
  }

  // ============================================================
  // PERSIST EVENT + BUILD RESULT
  // ============================================================

  private InboundWebhookResult persistAndRespond(
      WebhookEndpointEntity endpoint,
      InboundWebhookRequest request,
      Instant receivedAt,
      long startNanos,
      WebhookEventStatus status,
      int httpStatus,
      String signatureValue,
      String errorMessage,
      Map<String, Object> mappedVariables,
      UUID triggeredInstanceId) {

    int durationMs =
        (int) Math.min(Integer.MAX_VALUE, (System.nanoTime() - startNanos) / 1_000_000L);
    Instant now = clock.now();

    // Dedup key vẫn được lưu cho mọi status (audit trail), nhưng:
    //  - Chỉ PROCESSED mới tham gia unique index uq_we_endpoint_dedup_processed.
    //  - Các status khác (rejected_signature, processing_failed, ...) được phép
    //    trùng dedup_key → retry với cùng body có thể chạy lại bình thường.
    String dedupKey = computeDedupKey(request.rawBody(), signatureValue);

    WebhookEventEntity event =
        WebhookEventEntity.createReceived(
            endpoint.getId(),
            endpoint.getEnvironmentId(),
            request.httpMethod(),
            request.sourceIp(),
            request.userAgent(),
            sanitizeHeaders(request.headers()),
            truncate(request.rawBody(), 512 * 1024),
            request.rawBody() == null ? 0 : request.rawBody().length(),
            signatureValue,
            dedupKey,
            receivedAt);

    switch (status) {
      case PROCESSED ->
          event.markProcessed(mappedVariables, triggeredInstanceId, httpStatus, durationMs, now);
      case REJECTED_SIGNATURE -> event.markRejectedSignature(httpStatus, durationMs);
      case REJECTED_IP -> event.markRejectedIp(httpStatus, durationMs);
      case REJECTED_RATE_LIMIT -> event.markRejectedRateLimit(httpStatus, durationMs);
      case PROCESSING_FAILED -> event.markProcessingFailed(errorMessage, httpStatus, durationMs);
      case RECEIVED -> {
        /* no-op */
      }
    }

    try {
      events.save(event);
    } catch (DataIntegrityViolationException e) {
      // Race condition trên unique (endpoint_id, dedup_key) KHI status = PROCESSED.
      // Rejected status không nằm trong unique index nên không bị exception.
      log.info(
          "webhook_event_dedup_race endpointId={} dedupKey={} status={}",
          endpoint.getId(),
          dedupKey,
          status);
      return InboundWebhookResult.ok(WebhookEventStatus.DUPLICATED);
    }

    return switch (status) {
      case PROCESSED, DUPLICATED -> InboundWebhookResult.ok(status);
      default -> InboundWebhookResult.error(httpStatus, status, errorMessage);
    };
  }

  // ============================================================
  // HELPERS
  // ============================================================

  private boolean isIpAllowed(WebhookEndpointEntity endpoint, String sourceIp) {
    var allowlist = endpoint.getIpAllowlist();
    if (allowlist == null || allowlist.isEmpty()) {
      return true; // không cấu hình = cho phép tất cả
    }
    if (sourceIp == null || sourceIp.isBlank()) {
      return false;
    }
    return allowlist.stream()
        .filter(Objects::nonNull)
        .anyMatch(cidr -> cidrMatch(cidr.trim(), sourceIp));
  }

  private boolean cidrMatch(String cidr, String ip) {
    // MVP: hỗ trợ exact IP match; CIDR support để phase sau
    if (!cidr.contains("/")) {
      return cidr.equals(ip);
    }
    // Minimal CIDR: so sánh prefix theo cách đơn giản (dùng InetAddress nếu cần)
    try {
      String[] parts = cidr.split("/");
      java.net.InetAddress addr = java.net.InetAddress.getByName(ip);
      java.net.InetAddress net = java.net.InetAddress.getByName(parts[0]);
      int prefix = Integer.parseInt(parts[1]);
      byte[] a = addr.getAddress();
      byte[] n = net.getAddress();
      int full = prefix / 8;
      int rem = prefix % 8;
      for (int i = 0; i < full; i++) {
        if (a[i] != n[i]) return false;
      }
      if (rem > 0) {
        int mask = (0xFF << (8 - rem)) & 0xFF;
        return (a[full] & mask) == (n[full] & mask);
      }
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  private String computeDedupKey(String rawBody, String signature) {
    if (rawBody == null || rawBody.isBlank()) {
      return null;
    }
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(rawBody.getBytes(StandardCharsets.UTF_8));
      String hash = HexFormat.of().formatHex(digest);
      return hash.length() > 255 ? hash.substring(0, 255) : hash;
    } catch (Exception e) {
      return null;
    }
  }

  private Map<String, Object> sanitizeHeaders(Map<String, String> headers) {
    if (headers == null || headers.isEmpty()) {
      return Map.of();
    }
    Map<String, Object> sanitized = new LinkedHashMap<>();
    headers.forEach(
        (k, v) -> {
          if (k == null) return;
          String lower = k.toLowerCase();
          if (lower.equals("authorization") || lower.contains("secret")) {
            sanitized.put(k, "[REDACTED]");
          } else {
            sanitized.put(k, v);
          }
        });
    return sanitized;
  }

  private String truncate(String value, int max) {
    if (value == null) return null;
    return value.length() > max ? value.substring(0, max) : value;
  }

  private String safePrefix(String secret) {
    if (secret == null || secret.length() < 8) return "***";
    return secret.substring(0, 8) + "...";
  }

  /** Tạo bản copy endpoint có checksumKey = plaintext (đã decrypt) để truyền cho verifier. */
  private WebhookEndpointEntity withPlainKey(WebhookEndpointEntity source, String plainKey) {
    WebhookEndpointEntity copy = new WebhookEndpointEntity();
    copy.setId(source.getId());
    copy.setEnvironmentId(source.getEnvironmentId());
    copy.setName(source.getName());
    copy.setProvider(source.getProvider());
    copy.setSignatureHeader(source.getSignatureHeader());
    copy.setSignatureAlgorithm(source.getSignatureAlgorithm());
    copy.setChecksumKeyEncrypted(plainKey);
    copy.setChecksumKeyPrefix(source.getChecksumKeyPrefix());
    return copy;
  }
}
