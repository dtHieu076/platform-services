package com.workflowplatform.core.notification.integration;

public interface NotificationHttpDeliveryPort {

  boolean deliver(String targetUrl, String payloadJson, String signature);
}
