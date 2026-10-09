package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DeleteNotificationChannelCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteNotificationChannelUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationChannelRepositoryPort;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class DeleteNotificationChannelHandler implements DeleteNotificationChannelUseCase {
  private final NotificationChannelRepositoryPort repository;
  private final NotificationEnvironmentPort environments;

  public Void execute(DeleteNotificationChannelCommand command) {
    environments.resolve(command.environment());
    repository.delete(command.notificationChannelId());
    return null;
  }
}
