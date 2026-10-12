package com.workflowplatform.core.identityaccess.authentication.integration;

public interface PasswordEncoderPort {

  boolean matches(String rawPassword, String passwordHash);

  String hash(String rawPassword);

  /** BCrypt match giả để chống timing attack khi không tìm thấy user. */
  void performDummyMatch(String rawPassword);
}
