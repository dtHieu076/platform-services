package com.workflowplatform.core.inboundwebhook.util;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Trích xuất giá trị từ JSON theo dot-path (ví dụ `data.orderCode`, `items.0.id`). Không dùng thư
 * viện json-path bên ngoài để giảm dependency.
 */
public final class JsonPathExtractor {

  private JsonPathExtractor() {}

  /**
   * @param root node gốc
   * @param dotPath ví dụ `data.orderCode`, `items.0.id`, `status`
   * @return node tìm được, hoặc null nếu không tồn tại.
   */
  public static JsonNode extract(JsonNode root, String dotPath) {
    if (root == null || dotPath == null || dotPath.isBlank()) {
      return null;
    }
    String pointer = toJsonPointer(dotPath);
    JsonNode node = root.at(pointer);
    return node.isMissingNode() ? null : node;
  }

  /**
   * Chuyển `data.orderCode` → `/data/orderCode`. Hỗ trợ array index dạng `items.0.id` →
   * `/items/0/id`.
   */
  static String toJsonPointer(String dotPath) {
    String trimmed = dotPath.trim();
    if (trimmed.startsWith("/")) {
      return trimmed; // đã là JSON Pointer
    }
    return "/" + trimmed.replace(".", "/");
  }
}
