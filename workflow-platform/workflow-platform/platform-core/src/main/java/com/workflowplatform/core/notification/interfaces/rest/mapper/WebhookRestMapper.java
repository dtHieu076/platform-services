package com.workflowplatform.core.notification.interfaces.rest.mapper;

import com.workflowplatform.core.notification.application.command.CreateWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionView;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateWebhookSubscriptionRequest;
import com.workflowplatform.core.notification.interfaces.rest.response.WebhookSubscriptionPageResponse;
import com.workflowplatform.core.notification.interfaces.rest.response.WebhookSubscriptionResponse;

public final class WebhookRestMapper {
    public CreateWebhookSubscriptionCommand toCommand(String environment, CreateWebhookSubscriptionRequest r) { return new CreateWebhookSubscriptionCommand(environment, r.targetUrl(), r.eventTypes(), r.description(), r.scopeProcessDefinitionId()); }
    public WebhookSubscriptionResponse toResponse(WebhookSubscriptionView v) { return new WebhookSubscriptionResponse(v); }
    public WebhookSubscriptionPageResponse toResponse(WebhookSubscriptionPageView v) { return new WebhookSubscriptionPageResponse(v); }
}
