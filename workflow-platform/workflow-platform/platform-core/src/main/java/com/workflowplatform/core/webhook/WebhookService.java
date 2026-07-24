package com.workflowplatform.core.webhook;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.webhook.dto.CreateWebhookRequest;
import com.workflowplatform.core.webhook.dto.WebhookResponse;

import java.util.UUID;

/**
 * Service contract for Webhook subscription use cases (UC-68).
 * Note: secret must be stored using two-way encryption (not a one-way hash)
 * so it can be used later to sign the HMAC payload, per the DB spec technical debt note.
 */
public interface WebhookService {

    // UC-68: create a new webhook subscription
    WebhookResponse create(String environment, CreateWebhookRequest request);

    // UC-68: list webhook subscriptions
    PageResponse<WebhookResponse> list(String environment, Integer page, Integer pageSize);

    // UC-68: delete a webhook subscription
    void delete(String environment, UUID id);
}
