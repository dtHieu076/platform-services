package com.reportplatform.core.consumer.interfaces.rest.mapper;

import com.reportplatform.core.consumer.application.command.RegisterConsumerCommand;
import com.reportplatform.core.consumer.application.command.UpdateConsumerCommand;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.application.view.WebhookSecretRotatedView;
import com.reportplatform.core.consumer.interfaces.rest.dto.request.RegisterConsumerRequest;
import com.reportplatform.core.consumer.interfaces.rest.dto.request.UpdateConsumerRequest;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerRegisteredResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerSummaryResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.WebhookSecretRotatedResponse;

import java.util.UUID;

public final class ConsumerRestMapper {
    private ConsumerRestMapper() {}

    public static RegisterConsumerCommand toCommand(RegisterConsumerRequest r) {
        return new RegisterConsumerCommand(r.tenantId(), r.consumerCode(), r.name(),
                r.description(), r.webhookUrl());
    }
    public static UpdateConsumerCommand toCommand(UUID id, UpdateConsumerRequest r) {
        return new UpdateConsumerCommand(id, r.name(), r.description(), r.webhookUrl());
    }

    public static ConsumerResponse toResponse(ConsumerView v) {
        return new ConsumerResponse(
                v.id(), v.tenantId(), v.consumerCode(), v.name(), v.description(),
                v.apiKeyPrefix(), v.webhookUrl(), v.webhookSecretSet(),
                v.status(), v.createdAt(), v.updatedAt()
        );
    }
    public static ConsumerSummaryResponse toResponse(ConsumerSummaryView v) {
        return new ConsumerSummaryResponse(v.id(), v.tenantId(), v.consumerCode(), v.name(),
                v.apiKeyPrefix(), v.status(), v.createdAt());
    }
    public static ConsumerRegisteredResponse toResponse(ConsumerRegisteredView v) {
        return new ConsumerRegisteredResponse(toResponse(v.consumer()), v.rawApiKey(), v.rawWebhookSecret());
    }
    public static WebhookSecretRotatedResponse toResponse(WebhookSecretRotatedView v) {
        return new WebhookSecretRotatedResponse(toResponse(v.consumer()), v.rawWebhookSecret());
    }
}
