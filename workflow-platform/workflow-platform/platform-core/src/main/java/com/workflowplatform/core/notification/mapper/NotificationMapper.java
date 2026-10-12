package com.workflowplatform.core.notification.mapper;

import com.workflowplatform.core.notification.dto.response.AlertNotificationResponse;
import com.workflowplatform.core.notification.dto.response.AlertRuleResponse;
import com.workflowplatform.core.notification.dto.response.NotificationChannelResponse;
import com.workflowplatform.core.notification.dto.response.WebhookDeliveryLogResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionResponse;
import com.workflowplatform.core.notification.entity.AlertNotificationEntity;
import com.workflowplatform.core.notification.entity.AlertRuleEntity;
import com.workflowplatform.core.notification.entity.NotificationChannelEntity;
import com.workflowplatform.core.notification.entity.WebhookDeliveryLogEntity;
import com.workflowplatform.core.notification.entity.WebhookSubscriptionEntity;
import java.util.List;
import java.util.Map;

public final class NotificationMapper {

  private NotificationMapper() {}

  // ============================================================
  // ALERT RULE
  // ============================================================

  public static AlertRuleResponse toAlertRule(AlertRuleEntity e) {
    if (e == null) {
      return null;
    }
    return new AlertRuleResponse(
        e.getId(),
        e.getName(),
        e.getMetricType(),
        e.getComparisonOperator(),
        e.getThresholdValue(),
        e.getWindowMinutes(),
        e.getNotificationChannelId() == null ? List.of() : List.of(e.getNotificationChannelId()),
        e.getOwnerTeamId(),
        e.getExtraFilters(),
        e.isEnabled(),
        e.getCreatedAt());
  }

  // ============================================================
  // ALERT NOTIFICATION
  // ============================================================

  public static AlertNotificationResponse toAlertNotification(AlertNotificationEntity e) {
    if (e == null) {
      return null;
    }
    return new AlertNotificationResponse(
        e.getId(), e.getAlertRuleId(), e.getPayload(), e.getTriggeredAt());
  }

  // ============================================================
  // NOTIFICATION CHANNEL
  // ============================================================

  public static NotificationChannelResponse toChannel(NotificationChannelEntity e) {
    if (e == null) {
      return null;
    }
    return new NotificationChannelResponse(e.getId(), e.getName(), e.getType(), e.getCreatedAt());
  }

  // ============================================================
  // WEBHOOK SUBSCRIPTION
  // ============================================================

  public static WebhookSubscriptionResponse toWebhookSubscription(WebhookSubscriptionEntity e) {
    if (e == null) {
      return null;
    }
    return new WebhookSubscriptionResponse(
        e.getId(), e.getTargetUrl(), e.eventTypes(), e.isActive(), e.getCreatedAt());
  }

  // ============================================================
  // WEBHOOK DELIVERY LOG
  // ============================================================

  public static WebhookDeliveryLogResponse toDeliveryLog(WebhookDeliveryLogEntity e) {
    if (e == null) {
      return null;
    }
    return new WebhookDeliveryLogResponse(
        e.getId(),
        e.getWebhookSubscriptionId(),
        e.getEventType(),
        e.getStatus(),
        e.getAttemptCount(),
        e.getErrorMessage(),
        Map.of("raw", e.getPayloadJson()),
        e.getDeliveredAt());
  }
}
