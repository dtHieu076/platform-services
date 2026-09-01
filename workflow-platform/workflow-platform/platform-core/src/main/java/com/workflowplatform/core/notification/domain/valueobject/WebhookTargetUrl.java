package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;

public record WebhookTargetUrl(String value) {
    public WebhookTargetUrl {
        Objects.requireNonNull(value, "targetUrl");
        value = value.trim();
        if (!(value.startsWith("http://") || value.startsWith("https://"))) {
            throw new IllegalArgumentException("webhook targetUrl must start with http:// or https://");
        }
    }
    public static WebhookTargetUrl of(String value) { return new WebhookTargetUrl(value); }
}
