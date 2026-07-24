package com.reportplatform.core.consumer.application.port.out;

public interface ApiKeyGenerator {
    GeneratedApiKey generate();
    record GeneratedApiKey(String rawKey, String prefix) {}
}
