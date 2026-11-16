package com.workflowplatform.core.outboundwebhook.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookEndpointDto.*;
import com.workflowplatform.core.outboundwebhook.entity.*;
import com.workflowplatform.core.outboundwebhook.repository.*;
import com.workflowplatform.core.outboundwebhook.service.*;
import com.workflowplatform.core.platform.security.crypto.*;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.security.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional
@RequiredArgsConstructor
public class OutboundWebhookEndpointServiceImpl implements OutboundWebhookEndpointService {
  private final OutboundWebhookEndpointRepository repo;
  private final OutboundWebhookSubscriptionRepository subscriptions;
  private final OutboundWebhookHttpClient client;
  private final AesGcmCipher cipher;
  private final HmacSigner signer;
  private final ClockPort clock;
  private final ObjectMapper mapper;
  private final SecureRandom random = new SecureRandom();

  public CreatedResponse create(UUID env, CreateRequest req, ActorPrincipal actor) {
    access(actor, req.ownerTeamId());
    if (repo.existsByEnvironmentIdAndNameIgnoreCaseAndDeletedAtIsNull(env, req.name()))
      throw new IllegalArgumentException("ENDPOINT_NAME_EXISTS");
    String raw = secret();
    var e =
        OutboundWebhookEndpointEntity.create(
            env,
            req.name(),
            req.description(),
            req.targetUrl(),
            cipher.encrypt(raw),
            prefix(raw),
            req.ownerTeamId(),
            req.rateLimitPerSecond() == null ? 10 : req.rateLimitPerSecond(),
            req.timeoutMs() == null ? 15000 : req.timeoutMs(),
            actor.id(),
            clock.now());
    return new CreatedResponse(Response.from(repo.save(e)), raw);
  }

  public Response update(UUID env, UUID id, UpdateRequest req, ActorPrincipal actor) {
    var e = load(env, id, actor);
    access(actor, req.ownerTeamId());
    e.update(
        req.name(),
        req.description(),
        req.targetUrl(),
        req.ownerTeamId(),
        req.rateLimitPerSecond(),
        req.timeoutMs(),
        clock.now());
    return Response.from(repo.save(e));
  }

  public void pause(UUID env, UUID id, ActorPrincipal actor) {
    var e = load(env, id, actor);
    e.pause(clock.now());
    repo.save(e);
  }

  public void activate(UUID env, UUID id, ActorPrincipal actor) {
    var e = load(env, id, actor);
    e.activate(clock.now());
    repo.save(e);
  }

  public void delete(UUID env, UUID id, ActorPrincipal actor) {
    var e = load(env, id, actor);
    if (!subscriptions.findByEndpointIdAndDeletedAtIsNull(id).isEmpty())
      throw new IllegalStateException("ENDPOINT_HAS_SUBSCRIPTIONS");
    e.delete(clock.now());
    repo.save(e);
  }

  public CreatedResponse rotateSecret(
      UUID env, UUID id, RotateSecretRequest req, ActorPrincipal actor) {
    var e = load(env, id, actor);
    String raw = secret();
    int grace =
        req == null || req.gracePeriodMinutes() == null
            ? 60
            : Math.max(0, Math.min(1440, req.gracePeriodMinutes()));
    e.rotateSecret(
        cipher.encrypt(raw), prefix(raw), clock.now().plusSeconds(grace * 60L), clock.now());
    return new CreatedResponse(Response.from(repo.save(e)), raw);
  }

  @Override
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public TestResponse test(
      UUID environmentId, UUID endpointId, TestRequest request, ActorPrincipal actor) {
    OutboundWebhookEndpointEntity endpoint = load(environmentId, endpointId, actor);
    UUID eventId = UUID.randomUUID();
    UUID deliveryId = UUID.randomUUID();
    Instant occurredAt = clock.now();
    try {
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("eventId", eventId);
      payload.put("deliveryId", deliveryId);
      payload.put("eventType", "webhook.test");
      payload.put("schemaVersion", "1.0");
      payload.put("occurredAt", occurredAt);
      payload.put("environmentId", environmentId);
      payload.put("endpointId", endpointId);
      payload.put(
          "data",
          request == null || request.samplePayload() == null ? Map.of() : request.samplePayload());
      String body = mapper.writeValueAsString(payload);
      long timestamp = occurredAt.getEpochSecond();
      String decryptedSecret = cipher.decrypt(endpoint.getSecretEncrypted());
      String signature = signer.sign(timestamp + "." + body, decryptedSecret);
      OutboundWebhookHttpClient.DeliveryRequest deliveryRequest =
          new OutboundWebhookHttpClient.DeliveryRequest(
              endpoint.getTargetUrl(),
              body,
              signature,
              timestamp,
              endpoint.getTimeoutMs(),
              deliveryId.toString(),
              "webhook.test",
              "1.0");
      OutboundWebhookHttpClient.DeliveryResult result = client.deliver(deliveryRequest);
      return new TestResponse(
          result.httpStatus(),
          result.latencyMs(),
          result.success(),
          result.responseBodyPreview(),
          result.errorMessage());
    } catch (Exception exception) {
      return new TestResponse(null, 0, false, null, resolveErrorMessage(exception));
    }
  }

  private String resolveErrorMessage(Exception exception) {
    String message = exception.getMessage();
    if (message == null || message.isBlank()) {
      return exception.getClass().getSimpleName();
    }
    return exception.getClass().getSimpleName() + ": " + message;
  }

  private OutboundWebhookEndpointEntity load(UUID env, UUID id, ActorPrincipal a) {
    var e =
        repo.findByIdAndEnvironmentIdAndDeletedAtIsNull(id, env)
            .orElseThrow(() -> new IllegalArgumentException("ENDPOINT_NOT_FOUND"));
    access(a, e.getOwnerTeamId());
    return e;
  }

  private void access(ActorPrincipal a, UUID team) {
    if (!a.isPlatformAdmin() && (team == null || !a.teamScopeIds().contains(team)))
      throw new SecurityException("ACCESS_DENIED");
  }

  private String secret() {
    byte[] b = new byte[32];
    random.nextBytes(b);
    return "whsec_" + Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }

  private String prefix(String v) {
    return v.substring(0, Math.min(12, v.length()));
  }
}
