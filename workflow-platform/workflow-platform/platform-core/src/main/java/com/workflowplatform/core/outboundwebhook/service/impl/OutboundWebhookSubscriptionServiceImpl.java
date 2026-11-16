package com.workflowplatform.core.outboundwebhook.service.impl;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookSubscriptionDto.*;
import com.workflowplatform.core.outboundwebhook.entity.*;
import com.workflowplatform.core.outboundwebhook.repository.*;
import com.workflowplatform.core.outboundwebhook.service.*;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OutboundWebhookSubscriptionServiceImpl implements OutboundWebhookSubscriptionService {
  private final OutboundWebhookSubscriptionRepository repo;
  private final OutboundWebhookEndpointRepository endpoints;
  private final ClockPort clock;

  public OutboundWebhookSubscriptionServiceImpl(
      OutboundWebhookSubscriptionRepository r, OutboundWebhookEndpointRepository e, ClockPort c) {
    repo = r;
    endpoints = e;
    clock = c;
  }

  public Response create(UUID env, CreateRequest r, ActorPrincipal a) {
    access(a, r.ownerTeamId());
    var ep =
        endpoints
            .findByIdAndEnvironmentIdAndDeletedAtIsNull(r.endpointId(), env)
            .orElseThrow(() -> new IllegalArgumentException("ENDPOINT_NOT_FOUND"));
    access(a, ep.getOwnerTeamId());
    var s =
        OutboundWebhookSubscriptionEntity.create(
            env,
            ep.getId(),
            r.name(),
            r.description(),
            r.eventTypes(),
            r.filter(),
            r.trigger(),
            r.deliveryPolicy(),
            r.ownerTeamId(),
            r.priority() == null ? 0 : r.priority(),
            r.startAt(),
            r.endAt(),
            a.id(),
            clock.now());
    return Response.from(repo.save(s));
  }

  public Response update(UUID env, UUID id, UpdateRequest r, ActorPrincipal a) {
    var s = load(env, id, a);
    access(a, r.ownerTeamId());
    s.update(
        r.name(),
        r.description(),
        r.eventTypes(),
        r.filter(),
        r.trigger(),
        r.deliveryPolicy(),
        r.ownerTeamId(),
        r.priority() == null ? 0 : r.priority(),
        r.startAt(),
        r.endAt(),
        clock.now());
    return Response.from(repo.save(s));
  }

  public void pause(UUID env, UUID id, ActorPrincipal a) {
    var s = load(env, id, a);
    s.pause(clock.now());
    repo.save(s);
  }

  public void activate(UUID env, UUID id, ActorPrincipal a) {
    var s = load(env, id, a);
    s.activate(clock.now());
    repo.save(s);
  }

  public void delete(UUID env, UUID id, ActorPrincipal a) {
    var s = load(env, id, a);
    s.delete(clock.now());
    repo.save(s);
  }

  public TestMatchResponse testMatch(UUID env, UUID id, TestMatchRequest r, ActorPrincipal a) {
    var s = load(env, id, a);
    return new TestMatchResponse(
        s.matches(
            r.eventType(), r.payload(), r.occurredAt() == null ? clock.now() : r.occurredAt()));
  }

  private OutboundWebhookSubscriptionEntity load(UUID env, UUID id, ActorPrincipal a) {
    var s =
        repo.findByIdAndEnvironmentIdAndDeletedAtIsNull(id, env)
            .orElseThrow(() -> new IllegalArgumentException("SUBSCRIPTION_NOT_FOUND"));
    access(a, s.getOwnerTeamId());
    return s;
  }

  private void access(ActorPrincipal a, UUID team) {
    if (!a.isPlatformAdmin() && !a.teamScopeIds().contains(team))
      throw new SecurityException("ACCESS_DENIED");
  }
}
