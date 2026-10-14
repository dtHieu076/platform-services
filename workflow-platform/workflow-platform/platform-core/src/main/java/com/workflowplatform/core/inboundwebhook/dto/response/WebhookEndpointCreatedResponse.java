package com.workflowplatform.core.inboundwebhook.dto.response;

import java.util.Objects;

/**
 * Response khi vừa tạo endpoint hoặc rotate secret — chứa checksumKey plaintext. Chỉ trả về đúng 1
 * lần (show-once).
 */
public record WebhookEndpointCreatedResponse(
    WebhookEndpointResponse endpoint, String publicUrl, String checksumKey, String warning) {

  public static final String SHOW_ONCE_WARNING =
      "Checksum key chỉ hiển thị DUY NHẤT 01 LẦN. "
          + "Vui lòng sao chép và lưu trữ an toàn ngay bây giờ.";

  public WebhookEndpointCreatedResponse {
    Objects.requireNonNull(endpoint, "endpoint");
    Objects.requireNonNull(publicUrl, "publicUrl");
    Objects.requireNonNull(checksumKey, "checksumKey");
    warning = warning == null ? SHOW_ONCE_WARNING : warning;
  }
}
