package com.workflowplatform.core.identityaccess.authentication.integration.port;

public interface RefreshTokenGeneratorPort {

    String generate();

    String hash(String rawToken);
}