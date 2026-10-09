package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.UpdateAlertRuleCommand;
import com.workflowplatform.core.notification.application.mapper.AlertRuleViewMapper;
import com.workflowplatform.core.notification.application.port.in.UpdateAlertRuleUseCase;
import com.workflowplatform.core.notification.application.port.out.*;
import com.workflowplatform.core.notification.application.view.AlertRuleView;
import com.workflowplatform.core.notification.domain.model.AlertRule;
import com.workflowplatform.core.notification.domain.policy.AlertRulePolicy;
import com.workflowplatform.core.notification.domain.valueobject.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class UpdateAlertRuleHandler implements UpdateAlertRuleUseCase {
  private final AlertRuleRepositoryPort repository;
  private final NotificationEnvironmentPort environments;
  private final NotificationSecurityPort security;
  private final NotificationTimePort time;
  private final AlertRulePolicy policy;
  private final AlertRuleViewMapper mapper;

  public AlertRuleView execute(UpdateAlertRuleCommand command) {
    var env = environments.resolve(command.environment());
    security.assertTeamScope(command.ownerTeamId());
    var existing = repository.findById(command.alertRuleId()).orElseThrow();
    var channelId =
        command.notificationChannelIds().isEmpty()
            ? existing.notificationChannelId()
            : NotificationChannelId.of(command.notificationChannelIds().get(0));
    var rule =
        new AlertRule(
            AlertRuleId.of(command.alertRuleId()),
            env,
            command.name(),
            AlertMetricType.of(command.metricType()),
            AlertComparisonOperator.of(command.comparisonOperator()),
            AlertThreshold.of(command.thresholdValue()),
            AlertWindow.of(command.windowMinutes()),
            command.ownerTeamId(),
            channelId,
            command.extraFilters(),
            !Boolean.FALSE.equals(command.enabled()),
            existing.createdBy(),
            existing.createdAt(),
            time.now());
    policy.validate(rule);
    return mapper.toView(repository.save(rule));
  }
}
