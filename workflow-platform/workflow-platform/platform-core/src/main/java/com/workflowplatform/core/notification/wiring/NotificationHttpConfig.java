package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.port.out.NotificationHttpDeliveryPort;
import com.workflowplatform.core.notification.infrastructure.http.HttpWebhookDeliveryAdapter;
import org.springframework.context.annotation.*;
@Configuration public class NotificationHttpConfig { @Bean NotificationHttpDeliveryPort notificationHttpDeliveryPort(){return new HttpWebhookDeliveryAdapter();} }
