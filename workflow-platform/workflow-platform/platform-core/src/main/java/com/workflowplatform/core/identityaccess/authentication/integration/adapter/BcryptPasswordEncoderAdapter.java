package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.PasswordEncoderPort;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BcryptPasswordEncoderAdapter implements PasswordEncoderPort {

  private static final String DUMMY_HASH =
      "$2a$10$7EqJtq98hPqEX7fNZaFWoO5uXn0x8hV0bGq2Y8KXl2R2YuG1p5u6e";

  private final PasswordEncoder encoder;

  public BcryptPasswordEncoderAdapter(PasswordEncoder encoder) {
    this.encoder = Objects.requireNonNull(encoder, "encoder");
  }

  @Override
  public boolean matches(String rawPassword, String passwordHash) {
    if (rawPassword == null || passwordHash == null || passwordHash.isBlank()) {
      return false;
    }
    return encoder.matches(rawPassword, passwordHash);
  }

  @Override
  public String hash(String rawPassword) {
    Objects.requireNonNull(rawPassword, "rawPassword");
    return encoder.encode(rawPassword);
  }

  @Override
  public void performDummyMatch(String rawPassword) {
    encoder.matches(rawPassword == null ? "" : rawPassword, DUMMY_HASH);
  }
}
