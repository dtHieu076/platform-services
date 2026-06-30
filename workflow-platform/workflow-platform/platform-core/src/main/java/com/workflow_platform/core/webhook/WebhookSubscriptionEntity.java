package com.workflow_platform.core.webhook;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscriptionEntity extends BaseEntity {
    private UUID environmentId;
    private String name;
    private String targetUrl;
    private String secretHash;
    private String subscribedEvents;
    private String scopeProcessIds;
    private boolean isEnabled;
    private int retryMaxAttempts;
    private int retryBackoffMs;
    private UUID createdBy;
}
