package com.workflowplatform.core.identityaccess.authentication.application.port.out;

public interface AuthenticationCredentialPort {
    boolean matches(String rawPassword, String passwordHash);

    String hash(String rawPassword);
}
