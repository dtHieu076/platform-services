package com.reportplatform.core.provider.interfaces.rest.dto.response;

/**
 * Response duy nhất trả về khi register hoặc rotate.
 * {@code rawApiKey} chỉ xuất hiện 1 lần — client PHẢI lưu ngay.
 */
public record ProviderRegisteredResponse(
        ProviderResponse provider,
        String rawApiKey
) {}
