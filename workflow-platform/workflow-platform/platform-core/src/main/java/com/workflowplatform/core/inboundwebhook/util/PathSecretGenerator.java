package com.workflowplatform.core.inboundwebhook.util;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Sinh path secret 32 ký tự URL-safe (A-Za-z0-9). */
@Component
public class PathSecretGenerator {

  private static final String ALPHABET =
      "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
  private static final int LENGTH = 32;

  private final SecureRandom random = new SecureRandom();

  public String generate() {
    StringBuilder sb = new StringBuilder(LENGTH);
    for (int i = 0; i < LENGTH; i++) {
      sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return sb.toString();
  }
}
