package com.workflowplatform.core.integration.integration;

public interface ApiKeyHashPort {

  String generateRawSecret();

  String prefix(String rawSecret);

  String hash(String rawSecret);

  boolean matches(String rawSecret, String expectedHash);
}
