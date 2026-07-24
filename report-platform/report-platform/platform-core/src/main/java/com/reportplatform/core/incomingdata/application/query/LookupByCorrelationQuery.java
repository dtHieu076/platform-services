package com.reportplatform.core.incomingdata.application.query;

import java.util.UUID;

public record LookupByCorrelationQuery(UUID tenantId, String correlationId) {}
