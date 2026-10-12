package com.workflowplatform.core.integration.dto.response;

import java.util.UUID;

/**
 * Cross-module response: kết quả xác thực API key. Dùng bởi jobgateway để identify service trước
 * khi đăng ký worker.
 */
public record AuthenticatedServiceResponse(
    UUID serviceId, String serviceName, UUID environmentId, UUID ownerTeamId) {}
