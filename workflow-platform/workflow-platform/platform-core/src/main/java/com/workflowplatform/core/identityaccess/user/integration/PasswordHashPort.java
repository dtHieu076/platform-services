package com.workflowplatform.core.identityaccess.user.integration;

public interface PasswordHashPort {

  String hash(String rawPassword);

  boolean matches(String rawPassword, String passwordHash);

  String generateTemporaryPassword();
}
