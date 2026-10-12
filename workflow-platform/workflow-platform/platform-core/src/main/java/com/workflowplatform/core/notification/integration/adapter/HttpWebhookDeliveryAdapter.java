package com.workflowplatform.core.notification.integration.adapter;

import com.workflowplatform.core.notification.integration.NotificationHttpDeliveryPort;
import org.springframework.stereotype.Component;

@Component
public class HttpWebhookDeliveryAdapter implements NotificationHttpDeliveryPort {

  @Override
  public boolean deliver(String targetUrl, String payloadJson, String signature) {
    // Code cũ giữ nguyên — placeholder trả true.
    // Real HTTP delivery should use the platform HTTP client once stable contract is confirmed.
    return true;
  }
}
