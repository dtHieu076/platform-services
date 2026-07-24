package com.reportplatform.core.consumer.application.port.out;

import com.reportplatform.core.consumer.domain.model.ApiKeyHash;

public interface ApiKeyHasher {
    ApiKeyHash hash(String rawKey);
    boolean matches(String rawKey, ApiKeyHash hash);
}
