package com.workflowplatform.core.inboundwebhook.service.impl;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.inboundwebhook.dto.request.CreateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.RotateWebhookSecretRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.UpdateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookTestResultResponse;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.entity.enums.SignatureAlgorithm;
import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookActionType;
import com.workflowplatform.core.inboundwebhook.integration.adapter.SignatureVerifierRegistry;
import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.inboundwebhook.mapper.WebhookEndpointMapper;
import com.workflowplatform.core.inboundwebhook.policy.WebhookEndpointCreationPolicy;
import com.workflowplatform.core.inboundwebhook.policy.WebhookEndpointUpdatePolicy;
import com.workflowplatform.core.inboundwebhook.policy.WebhookPayloadMappingPolicy;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEndpointRepository;
import com.workflowplatform.core.inboundwebhook.service.WebhookEndpointCommandService;
import com.workflowplatform.core.inboundwebhook.service.WebhookPublicUrlResolver;
import com.workflowplatform.core.inboundwebhook.util.PathSecretGenerator;
import com.workflowplatform.core.platform.security.crypto.AesGcmCipher;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class WebhookEndpointCommandServiceImpl implements WebhookEndpointCommandService {

  private static final String RESOURCE_TYPE = "webhook_endpoint";

  private final WebhookEndpointRepository repo;
  private final PathSecretGenerator pathSecretGenerator;
  private final AesGcmCipher cipher;
  private final SignatureVerifierRegistry verifierRegistry;
  private final AuditLogWriter audit;
  private final ActorContextPort actorContext;
  private final ClockPort clock;

  private final WebhookEndpointCreationPolicy creationPolicy;
  private final WebhookEndpointUpdatePolicy updatePolicy;
  private final WebhookPayloadMappingPolicy mappingPolicy;

  private final WebhookPublicUrlResolver publicUrlResolver;

  // ============================================================
  // CREATE
  // ============================================================

  @Override
  public WebhookEndpointResponse create(
      UUID environmentId, CreateWebhookEndpointRequest request, UUID actorId) {

    creationPolicy.validateUniqueName(
        repo.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, request.name()));
    mappingPolicy.validate(request.payloadMapping());

    SignatureVerifierPort verifier = verifierRegistry.resolve(request.provider());
    String canonicalProvider = verifier.provider();
    WebhookActionType actionType = WebhookActionType.from(request.actionType());

    String pathSecret = pathSecretGenerator.generate();

    String checksumKeyPlain = request.checksumKey().trim();
    String checksumKeyEncrypted = cipher.encrypt(checksumKeyPlain);
    String checksumKeyPrefix =
        checksumKeyPlain.substring(0, Math.min(8, checksumKeyPlain.length()));

    Instant now = clock.now();

    WebhookEndpointEntity entity =
        WebhookEndpointEntity.createNew(
            environmentId,
            request.name(),
            request.description(),
            canonicalProvider,
            pathSecret,
            checksumKeyEncrypted,
            checksumKeyPrefix,
            defaultSignatureHeader(canonicalProvider),
            SignatureAlgorithm.HMAC_SHA256,
            actionType,
            request.targetProcessKey(),
            request.targetMessageName(),
            request.targetSignalName(),
            request.payloadMapping(),
            request.ipAllowlist(),
            request.rateLimitPerMin(),
            request.ownerTeamId(),
            actorId,
            now);

    WebhookEndpointEntity saved = repo.save(entity);

    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.create",
            RESOURCE_TYPE,
            saved.getId().toString(),
            saved.getName(),
            null,
            Map.of(
                "provider", saved.getProvider(),
                "actionType", saved.getActionType(),
                "enabled", saved.isEnabled(),
                "checksumKeyPrefix", saved.getChecksumKeyPrefix()),
            null,
            null,
            null));

    return WebhookEndpointMapper.toResponse(saved, publicUrlResolver.resolve());
  }

  // ============================================================
  // UPDATE
  // ============================================================

  @Override
  public WebhookEndpointResponse update(
      UUID environmentId, UUID endpointId, UpdateWebhookEndpointRequest request, UUID actorId) {

    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);
    updatePolicy.validateNotDeleted(entity);
    updatePolicy.validateUniqueName(
        repo.existsByEnvironmentIdAndNameAndDeletedAtIsNullAndIdNot(
            environmentId, request.name(), endpointId));
    mappingPolicy.validate(request.payloadMapping());

    WebhookActionType actionType = WebhookActionType.from(request.actionType());
    Map<String, Object> before = snapshot(entity);

    String newChecksumKeyEncrypted = null;
    String newChecksumKeyPrefix = null;
    if (request.checksumKey() != null && !request.checksumKey().isBlank()) {
      String plain = request.checksumKey().trim();
      newChecksumKeyEncrypted = cipher.encrypt(plain);
      newChecksumKeyPrefix = plain.substring(0, Math.min(8, plain.length()));
    }

    entity.update(
        request.name(),
        request.description(),
        actionType,
        request.targetProcessKey(),
        request.targetMessageName(),
        request.targetSignalName(),
        request.payloadMapping(),
        request.ipAllowlist(),
        request.rateLimitPerMin(),
        request.ownerTeamId(),
        newChecksumKeyEncrypted,
        newChecksumKeyPrefix,
        clock.now());

    WebhookEndpointEntity saved = repo.save(entity);

    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.update",
            RESOURCE_TYPE,
            saved.getId().toString(),
            saved.getName(),
            before,
            snapshot(saved),
            null,
            null,
            null));

    return WebhookEndpointMapper.toResponse(saved, publicUrlResolver.resolve());
  }

  // ============================================================
  // ROTATE SECRET
  // ============================================================

  @Override
  public WebhookEndpointResponse rotateSecret(
      UUID environmentId, UUID endpointId, RotateWebhookSecretRequest request, UUID actorId) {

    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);

    String newPlain = request.newChecksumKey().trim();
    String newEncrypted = cipher.encrypt(newPlain);
    String newPrefix = newPlain.substring(0, Math.min(8, newPlain.length()));

    entity.rotateChecksumKey(newEncrypted, newPrefix, clock.now());
    WebhookEndpointEntity saved = repo.save(entity);

    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.rotate_secret",
            RESOURCE_TYPE,
            saved.getId().toString(),
            saved.getName(),
            Map.of("prefix", entity.getChecksumKeyPrefix()),
            Map.of("prefix", newPrefix),
            request.reason(),
            null,
            null));

    return WebhookEndpointMapper.toResponse(saved, publicUrlResolver.resolve());
  }

  // ============================================================
  // ENABLE / DISABLE / DELETE
  // ============================================================

  @Override
  public void enable(UUID environmentId, UUID endpointId, UUID actorId) {
    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);
    entity.enable(clock.now());
    repo.save(entity);
    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.enable",
            RESOURCE_TYPE,
            endpointId.toString(),
            entity.getName(),
            Map.of("enabled", false),
            Map.of("enabled", true),
            null,
            null,
            null));
  }

  @Override
  public void disable(UUID environmentId, UUID endpointId, UUID actorId) {
    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);
    entity.disable(clock.now());
    repo.save(entity);
    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.disable",
            RESOURCE_TYPE,
            endpointId.toString(),
            entity.getName(),
            Map.of("enabled", true),
            Map.of("enabled", false),
            null,
            null,
            null));
  }

  @Override
  public void delete(UUID environmentId, UUID endpointId, UUID actorId) {
    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);
    entity.softDelete(clock.now());
    repo.save(entity);
    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "webhook.delete",
            RESOURCE_TYPE,
            endpointId.toString(),
            entity.getName(),
            Map.of("deleted", false),
            Map.of("deleted", true),
            null,
            null,
            null));
  }

  // ============================================================
  // TEST (local simulation — không gọi bên thứ 3)
  // ============================================================

  @Override
  public WebhookTestResultResponse test(UUID environmentId, UUID endpointId, UUID actorId) {
    WebhookEndpointEntity entity = loadOrThrow(environmentId, endpointId);

    long start = System.currentTimeMillis();
    String samplePayload = buildSamplePayload(entity);
    String plainKey = cipher.decrypt(entity.getChecksumKeyEncrypted());
    SignatureVerifierPort verifier = verifierRegistry.resolve(entity.getProvider());

    boolean signatureValid =
        verifier.verify(entity, samplePayload, plainKey, entity.getSignatureHeader());

    long elapsed = System.currentTimeMillis() - start;

    return new WebhookTestResultResponse(
        200,
        elapsed,
        signatureValid,
        false,
        signatureValid ? "Signature ok (simulated)." : "Signature verification failed.",
        clock.now());
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private WebhookEndpointEntity loadOrThrow(UUID environmentId, UUID endpointId) {
    return repo.findByIdAndEnvironmentIdAndDeletedAtIsNull(endpointId, environmentId)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.WEBHOOK_ENDPOINT_NOT_FOUND,
                    "Webhook endpoint not found: " + endpointId));
  }

  private static String defaultSignatureHeader(String provider) {
    if (provider == null) return "x-webhook-signature";
    return switch (provider.toLowerCase()) {
      case "payos" -> "x-payos-signature";
      case "stripe" -> "stripe-signature";
      default -> "x-webhook-signature";
    };
  }

  private static Map<String, Object> snapshot(WebhookEndpointEntity e) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("name", e.getName());
    m.put("description", e.getDescription());
    m.put("actionType", e.getActionType());
    m.put("targetProcessKey", e.getTargetProcessKey());
    m.put("targetMessageName", e.getTargetMessageName());
    m.put("targetSignalName", e.getTargetSignalName());
    m.put("rateLimitPerMin", e.getRateLimitPerMin());
    m.put("ipAllowlist", e.getIpAllowlist());
    m.put("ownerTeamId", e.getOwnerTeamId() == null ? null : e.getOwnerTeamId().toString());
    return m;
  }

  private static String buildSamplePayload(WebhookEndpointEntity entity) {
    String provider = entity.getProvider();
    String key = provider == null ? "" : provider.toLowerCase();
    return switch (key) {
      case "payos" -> "{\"code\":\"00\",\"data\":{\"orderCode\":12345,\"amount\":500000}}";
      case "stripe" -> "{\"id\":\"evt_test\",\"type\":\"payment_intent.succeeded\"}";
      default -> "{\"event\":\"test\",\"data\":{}}";
    };
  }
}
