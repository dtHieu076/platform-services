package com.workflowplatform.core.inboundwebhook.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Validate payload mapping trước khi lưu: - Variable name phải non-blank, match pattern identifier.
 * - JSONPath (dot-path) phải non-blank, không chứa khoảng trắng. - Giới hạn số lượng entry để tránh
 * abuse.
 */
@Component
public class WebhookPayloadMappingPolicy {

  private static final int MAX_ENTRIES = 100;
  private static final Pattern VARIABLE_NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]{0,127}$");

  public void validate(Map<String, String> mapping) {
    if (mapping == null || mapping.isEmpty()) {
      return;
    }
    if (mapping.size() > MAX_ENTRIES) {
      throw BusinessException.of(
          ErrorCode.WEBHOOK_PAYLOAD_MAPPING_INVALID,
          "Payload mapping vượt quá " + MAX_ENTRIES + " phần tử.");
    }
    for (Map.Entry<String, String> entry : mapping.entrySet()) {
      String variable = entry.getKey();
      String path = entry.getValue();

      if (variable == null || !VARIABLE_NAME.matcher(variable).matches()) {
        throw BusinessException.of(
            ErrorCode.WEBHOOK_PAYLOAD_MAPPING_INVALID,
            "Tên biến không hợp lệ: '" + variable + "'. Chỉ chấp nhận chữ, số, dấu gạch dưới.");
      }
      if (path == null || path.isBlank() || path.contains(" ")) {
        throw BusinessException.of(
            ErrorCode.WEBHOOK_PAYLOAD_MAPPING_INVALID,
            "Đường dẫn JSON không hợp lệ cho biến '" + variable + "'.");
      }
    }
  }
}
