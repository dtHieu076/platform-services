package com.workflowplatform.core.notification.service;

import com.workflowplatform.core.notification.dto.request.CreateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.request.UpdateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.response.AlertRulePageResponse;
import com.workflowplatform.core.notification.dto.response.AlertRuleResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.UUID;

public interface AlertRuleService {

  AlertRuleResponse create(
      UUID environmentId, CreateAlertRuleRequest request, ActorPrincipal actor);

  AlertRuleResponse update(
      UUID environmentId, UUID alertRuleId, UpdateAlertRuleRequest request, ActorPrincipal actor);

  void delete(UUID environmentId, UUID alertRuleId);

  AlertRulePageResponse list(UUID environmentId, ListRequest request);
}
