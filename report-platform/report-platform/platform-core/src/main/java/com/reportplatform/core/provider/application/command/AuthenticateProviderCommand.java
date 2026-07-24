package com.reportplatform.core.provider.application.command;

/**
 * Được filter security gọi để verify raw apiKey.
 * KHÔNG có tenantId — hệ thống tự resolve từ apiKeyPrefix + so hash.
 */
public record AuthenticateProviderCommand(String rawApiKey) {}
