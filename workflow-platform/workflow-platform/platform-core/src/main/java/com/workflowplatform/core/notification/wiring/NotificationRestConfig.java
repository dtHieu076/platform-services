package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.interfaces.rest.mapper.*;
import org.springframework.context.annotation.*;
@Configuration public class NotificationRestConfig {
 @Bean AlertRuleRestMapper alertRuleRestMapper(){return new AlertRuleRestMapper();}
 @Bean NotificationChannelRestMapper notificationChannelRestMapper(){return new NotificationChannelRestMapper();}
 @Bean WebhookRestMapper webhookRestMapper(){return new WebhookRestMapper();}
}
