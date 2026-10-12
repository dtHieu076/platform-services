package com.workflowplatform.core.notification.integration.adapter;

import com.workflowplatform.core.notification.integration.NotificationSigningPort;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class NotificationSigningAdapter implements NotificationSigningPort {

  @Override
  public String sign(String payload, String secret) {
    String input = (payload == null ? "" : payload) + ":" + (secret == null ? "" : secret);
    return Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
  }
}
