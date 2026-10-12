package com.workflowplatform.core.notification.integration.adapter;

import com.workflowplatform.core.notification.integration.NotificationTokenGeneratorPort;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class NotificationTokenGeneratorAdapter implements NotificationTokenGeneratorPort {

  private final SecureRandom random = new SecureRandom();

  @Override
  public String generateSecret(int byteLength) {
    byte[] bytes = new byte[Math.max(16, byteLength)];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
