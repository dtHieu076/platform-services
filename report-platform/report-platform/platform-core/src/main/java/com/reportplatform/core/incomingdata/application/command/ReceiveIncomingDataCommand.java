package com.reportplatform.core.incomingdata.application.command;

import java.util.UUID;

/**
 * Provider push data lên. TTL sẽ được resolve từ PlatformConfig ở application layer
 * — command chỉ mang input thô.
 */
public record ReceiveIncomingDataCommand(
        UUID tenantId,
        UUID providerId,
        String correlationId,
        String payloadJson
) {}
