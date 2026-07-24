package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.CreateNotificationChannelRequest;
import com.workflowplatform.core.alert.dto.NotificationChannelResponse;
import com.workflowplatform.core.common.response.PageResponse;

import java.util.Map;
import java.util.UUID;

/**
 * Service contract for Notification Channel use cases (UC-57).
 */
public interface NotificationChannelService {

    // UC-57: create a new notification channel
    NotificationChannelResponse create(String environment, CreateNotificationChannelRequest request);

    // UC-57: list notification channels
    PageResponse<NotificationChannelResponse> list(String environment, Integer page, Integer pageSize);

    // UC-57: send a test notification through the channel
    Map<String, Object> test(String environment, UUID id);
}
