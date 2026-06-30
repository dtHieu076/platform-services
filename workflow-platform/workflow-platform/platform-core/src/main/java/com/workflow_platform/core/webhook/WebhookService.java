package com.workflow_platform.core.webhook;

import com.workflow_platform.core.webhook.dto.*;
import java.util.List;
import java.util.UUID;

public interface WebhookService {
    WebhookResponse createWebhook(CreateWebhookRequest request);
    List<WebhookResponse> listWebhooks();
    void deleteWebhook(UUID id);
}