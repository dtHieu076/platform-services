package com.workflowplatform.core.notification.integration.adapter;

import com.workflowplatform.core.notification.integration.NotificationEncryptionPort;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class NotificationEncryptionAdapter implements NotificationEncryptionPort {

  @Override
  public String encrypt(String rawValue) {
    return Base64.getEncoder()
        .encodeToString((rawValue == null ? "" : rawValue).getBytes(StandardCharsets.UTF_8));
  }

  @Override
  public String decrypt(String encryptedValue) {
    return new String(Base64.getDecoder().decode(encryptedValue), StandardCharsets.UTF_8);
  }
}
