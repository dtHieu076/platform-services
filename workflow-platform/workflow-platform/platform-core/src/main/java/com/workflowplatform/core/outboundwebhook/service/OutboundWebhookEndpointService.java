package com.workflowplatform.core.outboundwebhook.service;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookEndpointDto.*;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.*;

public interface OutboundWebhookEndpointService {
  CreatedResponse create(UUID env, CreateRequest req, ActorPrincipal actor);

  Response update(UUID env, UUID id, UpdateRequest req, ActorPrincipal actor);

  void pause(UUID env, UUID id, ActorPrincipal actor);

  void activate(UUID env, UUID id, ActorPrincipal actor);

  void delete(UUID env, UUID id, ActorPrincipal actor);

  CreatedResponse rotateSecret(UUID env, UUID id, RotateSecretRequest req, ActorPrincipal actor);

  TestResponse test(UUID env, UUID id, TestRequest req, ActorPrincipal actor);
}
