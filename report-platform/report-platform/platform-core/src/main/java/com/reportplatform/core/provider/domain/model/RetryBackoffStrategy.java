package com.reportplatform.core.provider.domain.model;

/**
 * Chiến lược tính delay giữa các lần retry khi gọi pull callback tới provider.
 */
public enum RetryBackoffStrategy {
    FIXED,       // delay không đổi = initialDelayMs
    EXPONENTIAL  // delay = min(initialDelayMs * 2^(n-1), maxDelayMs)
}
