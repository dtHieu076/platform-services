package com.workflowplatform.core.outboundwebhook.service;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookSubscriptionDto.*;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.*;

public interface OutboundWebhookSubscriptionService {
  Response create(UUID env, CreateRequest req, ActorPrincipal actor);

  Response update(UUID env, UUID id, UpdateRequest req, ActorPrincipal actor);

  void pause(UUID env, UUID id, ActorPrincipal actor);

  void activate(UUID env, UUID id, ActorPrincipal actor);

  void delete(UUID env, UUID id, ActorPrincipal actor);

  TestMatchResponse testMatch(UUID env, UUID id, TestMatchRequest req, ActorPrincipal actor);
}
