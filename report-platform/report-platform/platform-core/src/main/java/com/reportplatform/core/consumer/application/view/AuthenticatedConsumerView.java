package com.reportplatform.core.consumer.application.view;

import java.util.UUID;

public record AuthenticatedConsumerView(UUID consumerId, UUID tenantId, String consumerCode) {}
