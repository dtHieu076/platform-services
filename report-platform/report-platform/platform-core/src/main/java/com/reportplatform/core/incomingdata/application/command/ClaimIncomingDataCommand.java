package com.reportplatform.core.incomingdata.application.command;

import java.util.UUID;

/**
 * Job service claim 1 data cụ thể trước khi render.
 * Được inject vào feature {@code job} — sử dụng qua UseCase interface.
 */
public record ClaimIncomingDataCommand(UUID tenantId, String correlationId, UUID jobId) {}
