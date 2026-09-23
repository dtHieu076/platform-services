package com.workflowplatform.core.identityaccess.authentication.application.port.out;
public interface RefreshTokenGeneratorPort {
    String generate();
    String hash(String rawToken);
}
