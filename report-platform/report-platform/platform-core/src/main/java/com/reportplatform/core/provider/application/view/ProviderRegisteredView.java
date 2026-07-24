package com.reportplatform.core.provider.application.view;

/**
 * View trả về NGAY LẦN DUY NHẤT khi register hoặc rotate.
 * {@code rawApiKey} là plaintext — sau đó KHÔNG bao giờ lộ nữa.
 * Client phải lưu ngay hoặc mất vĩnh viễn.
 */
public record ProviderRegisteredView(
        ProviderView provider,
        String rawApiKey
) {}
