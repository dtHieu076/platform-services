package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.mapper.*;
import com.workflowplatform.core.notification.application.port.out.*;
import com.workflowplatform.core.notification.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.*;
import org.springframework.context.annotation.*;
@Configuration public class NotificationPersistenceConfig {
 @Bean AlertRuleJpaMapper alertRuleJpaMapper(){return new AlertRuleJpaMapper();}
 @Bean NotificationChannelJpaMapper notificationChannelJpaMapper(){return new NotificationChannelJpaMapper();}
 @Bean AlertNotificationJpaMapper alertNotificationJpaMapper(){return new AlertNotificationJpaMapper();}
 @Bean WebhookSubscriptionJpaMapper webhookSubscriptionJpaMapper(){return new WebhookSubscriptionJpaMapper();}
 @Bean WebhookDeliveryLogJpaMapper webhookDeliveryLogJpaMapper(){return new WebhookDeliveryLogJpaMapper();}
 @Bean AlertRuleRepositoryPort alertRuleRepositoryPort(AlertRuleSpringDataRepository r, AlertRuleJpaMapper m, AlertRuleViewMapper v){return new JpaAlertRuleRepositoryAdapter(r,m,v);}
 @Bean NotificationChannelRepositoryPort notificationChannelRepositoryPort(NotificationChannelSpringDataRepository r, NotificationChannelJpaMapper m, NotificationChannelViewMapper v){return new JpaNotificationChannelRepositoryAdapter(r,m,v);}
 @Bean AlertNotificationRepositoryPort alertNotificationRepositoryPort(AlertNotificationSpringDataRepository r, AlertNotificationJpaMapper m){return new JpaAlertNotificationRepositoryAdapter(r,m);}
 @Bean WebhookSubscriptionRepositoryPort webhookSubscriptionRepositoryPort(WebhookSubscriptionSpringDataRepository r, WebhookSubscriptionJpaMapper m, WebhookSubscriptionViewMapper v){return new JpaWebhookSubscriptionRepositoryAdapter(r,m,v);}
 @Bean WebhookDeliveryLogRepositoryPort webhookDeliveryLogRepositoryPort(WebhookDeliveryLogSpringDataRepository r, WebhookDeliveryLogJpaMapper m, WebhookDeliveryLogViewMapper v){return new JpaWebhookDeliveryLogRepositoryAdapter(r,m,v);}
}
