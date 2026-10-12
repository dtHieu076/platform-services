package com.workflowplatform.core.identityaccess.authentication.integration;

public interface RefreshTokenGeneratorPort {

  String generate();

  String hash(String rawToken);
}
