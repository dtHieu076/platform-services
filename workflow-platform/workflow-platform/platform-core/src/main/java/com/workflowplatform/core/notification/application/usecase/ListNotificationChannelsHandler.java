package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListNotificationChannelsUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationChannelRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListNotificationChannelsHandler implements ListNotificationChannelsUseCase {
  private final NotificationChannelRepositoryPort repository;

  public NotificationChannelPageView execute(ListNotificationChannelsQuery query) {
    return repository.list(query);
  }
}
