package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.mapper.*;
import com.workflowplatform.core.notification.application.port.in.*;
import com.workflowplatform.core.notification.application.port.out.*;
import com.workflowplatform.core.notification.application.usecase.*;
import com.workflowplatform.core.notification.domain.policy.*;
import com.workflowplatform.core.notification.infrastructure.transaction.*;
import java.time.Instant;
import org.springframework.context.annotation.*;
@Configuration public class NotificationTransactionConfig {
 @Bean NotificationTimePort notificationTimePort(){return Instant::now;}
 @Bean CreateAlertRuleUseCase createAlertRuleUseCase(AlertRuleRepositoryPort r, NotificationEnvironmentPort e, NotificationSecurityPort s, NotificationTimePort t, AlertRulePolicy p, AlertRuleViewMapper m){return new TransactionalCreateAlertRuleUseCase(new CreateAlertRuleHandler(r,e,s,t,p,m));}
 @Bean UpdateAlertRuleUseCase updateAlertRuleUseCase(AlertRuleRepositoryPort r, NotificationEnvironmentPort e, NotificationSecurityPort s, NotificationTimePort t, AlertRulePolicy p, AlertRuleViewMapper m){return new TransactionalUpdateAlertRuleUseCase(new UpdateAlertRuleHandler(r,e,s,t,p,m));}
 @Bean DeleteAlertRuleUseCase deleteAlertRuleUseCase(AlertRuleRepositoryPort r, NotificationEnvironmentPort e){return new TransactionalDeleteAlertRuleUseCase(new DeleteAlertRuleHandler(r,e));}
 @Bean ListAlertRulesUseCase listAlertRulesUseCase(AlertRuleRepositoryPort r){return new TransactionalListAlertRulesUseCase(new ListAlertRulesHandler(r));}
 @Bean CreateNotificationChannelUseCase createNotificationChannelUseCase(NotificationChannelRepositoryPort r, NotificationEnvironmentPort e, NotificationSecurityPort s, NotificationTimePort t, NotificationChannelPolicy p, NotificationChannelViewMapper m){return new TransactionalCreateNotificationChannelUseCase(new CreateNotificationChannelHandler(r,e,s,t,p,m));}
 @Bean DeleteNotificationChannelUseCase deleteNotificationChannelUseCase(NotificationChannelRepositoryPort r, NotificationEnvironmentPort e){return new TransactionalDeleteNotificationChannelUseCase(new DeleteNotificationChannelHandler(r,e));}
 @Bean ListNotificationChannelsUseCase listNotificationChannelsUseCase(NotificationChannelRepositoryPort r){return new TransactionalListNotificationChannelsUseCase(new ListNotificationChannelsHandler(r));}
 @Bean CreateWebhookSubscriptionUseCase createWebhookSubscriptionUseCase(WebhookSubscriptionRepositoryPort r, NotificationEnvironmentPort e, NotificationSecurityPort s, NotificationTokenGeneratorPort tg, NotificationEncryptionPort enc, NotificationTimePort t, WebhookSubscriptionPolicy p, WebhookSubscriptionViewMapper m){return new TransactionalCreateWebhookSubscriptionUseCase(new CreateWebhookSubscriptionHandler(r,e,s,tg,enc,t,p,m));}
 @Bean DeleteWebhookSubscriptionUseCase deleteWebhookSubscriptionUseCase(WebhookSubscriptionRepositoryPort r, NotificationEnvironmentPort e){return new TransactionalDeleteWebhookSubscriptionUseCase(new DeleteWebhookSubscriptionHandler(r,e));}
 @Bean ListWebhookSubscriptionsUseCase listWebhookSubscriptionsUseCase(WebhookSubscriptionRepositoryPort r){return new TransactionalListWebhookSubscriptionsUseCase(new ListWebhookSubscriptionsHandler(r));}
 @Bean DispatchWebhookEventUseCase dispatchWebhookEventUseCase(WebhookSubscriptionRepositoryPort s, WebhookDeliveryLogRepositoryPort l, NotificationEncryptionPort enc, NotificationSigningPort sign, NotificationHttpDeliveryPort http, NotificationTimePort t, WebhookDeliveryPolicy p){return new TransactionalDispatchWebhookEventUseCase(new DispatchWebhookEventHandler(s,l,enc,sign,http,t,p));}
}
