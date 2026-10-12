package com.workflowplatform.core.integration.integration;

/**
 * Outbound Port cho Secret Store capability (US-091, BR-055/056/057).
 *
 * <p>Capability này chịu trách nhiệm bảo vệ secret material và trả về một tham chiếu opaque để lưu
 * trữ lâu dài. Raw secret không bao giờ được lưu trực tiếp trong DB nghiệp vụ.
 */
public interface SecretStorePort {

  /** Bảo vệ secret material và trả về tham chiếu opaque. */
  String store(String rawSecret);

  /** Đối soát một raw secret với reference đã lưu. */
  boolean verify(String rawSecret, String reference);
}
