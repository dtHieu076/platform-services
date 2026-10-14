package com.workflowplatform.core.inboundwebhook.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class WebhookEndpointCreationPolicy {

  public void validateUniqueName(boolean nameAlreadyExists) {
    if (nameAlreadyExists) {
      throw BusinessException.of(
          ErrorCode.WEBHOOK_ENDPOINT_NAME_EXISTS,
          "Đã tồn tại webhook endpoint với tên này trong environment hiện tại.");
    }
  }
}
