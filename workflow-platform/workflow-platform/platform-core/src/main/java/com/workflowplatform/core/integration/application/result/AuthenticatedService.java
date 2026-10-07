package com.workflowplatform.core.integration.application.result;

import java.util.UUID;

/** Thông tin Service đã xác thực từ API key. Trả về bởi {@code ServiceApiKeyAuthenticationPort}. */
public record AuthenticatedService(
    UUID serviceId, String serviceName, UUID environmentId, UUID ownerTeamId) {}
