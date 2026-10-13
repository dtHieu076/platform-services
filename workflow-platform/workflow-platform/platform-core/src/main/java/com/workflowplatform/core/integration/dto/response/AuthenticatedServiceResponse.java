package com.workflowplatform.core.integration.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Cross-module response: kết quả xác thực API key. Được tạo khi SDK handshake, được lưu trong
 * WebSocket session attributes, và được đọc lại khi SDK gửi message Register.
 *
 * <p>Bổ sung {@code maxConcurrentTasks} và {@code maxTasksPerSecond} — đây là policy do admin set
 * khi đăng ký service, không phải SDK tự khai báo.
 */
public record AuthenticatedServiceResponse(
    UUID serviceId,
    String serviceName,
    UUID environmentId,
    UUID ownerTeamId,
    Integer maxConcurrentTasks,
    BigDecimal maxTasksPerSecond) {}
