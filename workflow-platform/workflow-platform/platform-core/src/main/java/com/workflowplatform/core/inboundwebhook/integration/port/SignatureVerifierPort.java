package com.workflowplatform.core.inboundwebhook.integration.port;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;

/**
 * Strategy cho từng provider. Mỗi provider có scheme ký khác nhau:
 *  - PayOS: sort key alphabetically → query string → HMAC-SHA256
 *  - Stripe: HMAC-SHA256(timestamp + "." + payload)
 *  - Generic: HMAC-SHA256(raw body)
 */
public interface SignatureVerifierPort {

  /** Provider mà adapter này phụ trách. Registry dùng làm key. */
  String provider();

  /**
   * Verify signature của request.
   *
   * @param endpoint endpoint config (chứa checksum key đã decrypt)
   * @param rawBody raw body dạng string (KHÔNG parse-rồi-reserialize)
   * @param signature giá trị signature nhận được từ header (có thể null/blank)
   * @param signatureHeader tên header chứa signature (case-insensitive)
   * @return true nếu hợp lệ
   */
  boolean verify(
      WebhookEndpointEntity endpoint,
      String rawBody,
      String signature,
      String signatureHeader);
}
