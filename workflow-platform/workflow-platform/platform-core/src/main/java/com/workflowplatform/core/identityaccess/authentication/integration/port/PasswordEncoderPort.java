package com.workflowplatform.core.identityaccess.authentication.integration.port;

public interface PasswordEncoderPort {

    boolean matches(String rawPassword, String passwordHash);

    /** BCrypt match giả để chống timing attack khi không tìm thấy user. */
    void performDummyMatch(String rawPassword);
}