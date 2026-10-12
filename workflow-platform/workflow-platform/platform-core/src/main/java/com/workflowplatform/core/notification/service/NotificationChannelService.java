package com.workflowplatform.core.notification.service;

import com.workflowplatform.core.notification.dto.request.CreateNotificationChannelRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.NotificationChannelPageResponse;
import com.workflowplatform.core.notification.dto.response.NotificationChannelResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.UUID;

public interface NotificationChannelService {

  NotificationChannelResponse create(
      UUID environmentId, CreateNotificationChannelRequest request, ActorPrincipal actor);

  void delete(UUID environmentId, UUID channelId);

  NotificationChannelPageResponse list(UUID environmentId, ListRequest request);
}
