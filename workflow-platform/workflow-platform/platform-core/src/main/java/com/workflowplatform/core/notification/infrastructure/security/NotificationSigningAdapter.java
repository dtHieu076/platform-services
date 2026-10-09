package com.workflowplatform.core.notification.infrastructure.security;

import com.workflowplatform.core.notification.application.port.out.NotificationSigningPort;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public final class NotificationSigningAdapter implements NotificationSigningPort {
  @Override
  public String sign(String payload, String secret) {
    String input = (payload == null ? "" : payload) + ":" + (secret == null ? "" : secret);
    return Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
  }
}
