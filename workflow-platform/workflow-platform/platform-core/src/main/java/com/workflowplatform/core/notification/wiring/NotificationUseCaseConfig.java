package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.mapper.*;
import com.workflowplatform.core.notification.domain.policy.*;
import org.springframework.context.annotation.*;
@Configuration public class NotificationUseCaseConfig {
 @Bean AlertRuleViewMapper alertRuleViewMapper(){return new AlertRuleViewMapper();}
 @Bean NotificationChannelViewMapper notificationChannelViewMapper(){return new NotificationChannelViewMapper();}
 @Bean AlertNotificationViewMapper alertNotificationViewMapper(){return new AlertNotificationViewMapper();}
 @Bean WebhookSubscriptionViewMapper webhookSubscriptionViewMapper(){return new WebhookSubscriptionViewMapper();}
 @Bean WebhookDeliveryLogViewMapper webhookDeliveryLogViewMapper(){return new WebhookDeliveryLogViewMapper();}
 @Bean AlertRulePolicy alertRulePolicy(){return new AlertRulePolicy();}
 @Bean NotificationChannelPolicy notificationChannelPolicy(){return new NotificationChannelPolicy();}
 @Bean WebhookSubscriptionPolicy webhookSubscriptionPolicy(){return new WebhookSubscriptionPolicy();}
 @Bean WebhookDeliveryPolicy webhookDeliveryPolicy(){return new WebhookDeliveryPolicy();}
 @Bean NotificationScopePolicy notificationScopePolicy(){return new NotificationScopePolicy();}
}
