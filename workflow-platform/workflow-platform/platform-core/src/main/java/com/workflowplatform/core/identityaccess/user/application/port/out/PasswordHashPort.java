package com.workflowplatform.core.identityaccess.user.application.port.out;

/**
 * Outbound Port cung cấp khả năng băm mật khẩu Bcrypt, đối soát mật khẩu
 * và sinh mật khẩu tạm thời ngẫu nhiên 16 ký tự an toàn.
 */
public interface PasswordHashPort {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);

    String generateTemporaryPassword();
}
