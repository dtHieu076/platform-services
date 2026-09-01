package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.port.in.DispatchWebhookEventUseCase;
import com.workflowplatform.core.notification.infrastructure.webhook.WebhookDispatcher;
import org.springframework.context.annotation.*;
@Configuration public class NotificationWebhookConfig { @Bean WebhookDispatcher webhookDispatcher(DispatchWebhookEventUseCase useCase){return new WebhookDispatcher(useCase);} }
