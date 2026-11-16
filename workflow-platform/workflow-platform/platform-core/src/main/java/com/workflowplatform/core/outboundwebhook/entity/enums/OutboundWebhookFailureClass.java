package com.workflowplatform.core.outboundwebhook.entity.enums;

public enum OutboundWebhookFailureClass {
  TIMEOUT,
  NETWORK,
  HTTP_4XX,
  HTTP_5XX,
  SIGNATURE,
  SERIALIZATION,
  CONFIGURATION;

  public static OutboundWebhookFailureClass classify(Integer status, String error) {
    if (status == null)
      return error != null && error.toLowerCase().contains("timeout") ? TIMEOUT : NETWORK;
    if (status == 401 || status == 403) return SIGNATURE;
    if (status == 408 || status == 429) return TIMEOUT;
    if (status >= 500) return HTTP_5XX;
    if (status >= 400) return HTTP_4XX;
    return null;
  }
}
