package com.workflowplatform.core.platform.security.token;

public interface SecureTokenGenerator {
    String generateToken(int byteLength);
}
