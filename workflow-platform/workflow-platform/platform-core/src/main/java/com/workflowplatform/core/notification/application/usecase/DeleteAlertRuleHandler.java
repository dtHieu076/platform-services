package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DeleteAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteAlertRuleUseCase;
import com.workflowplatform.core.notification.application.port.out.AlertRuleRepositoryPort;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class DeleteAlertRuleHandler implements DeleteAlertRuleUseCase {
  private final AlertRuleRepositoryPort repository;
  private final NotificationEnvironmentPort environments;

  public Void execute(DeleteAlertRuleCommand command) {
    environments.resolve(command.environment());
    repository.delete(command.alertRuleId());
    return null;
  }
}
