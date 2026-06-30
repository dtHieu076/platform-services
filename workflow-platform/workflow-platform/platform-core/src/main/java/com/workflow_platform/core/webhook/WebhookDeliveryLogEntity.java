package com.workflow_platform.core.webhook;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "webhook_delivery_logs")
public class WebhookDeliveryLogEntity extends BaseEntity {
    private UUID webhookSubscriptionId;
    private String eventType;
    private String eventPayload;
    private Integer httpStatusCode;
    private String responseBody;
    private int attemptNumber;
    private boolean isSuccess;
    private String errorMessage;
    private ZonedDateTime sentAt;
}
