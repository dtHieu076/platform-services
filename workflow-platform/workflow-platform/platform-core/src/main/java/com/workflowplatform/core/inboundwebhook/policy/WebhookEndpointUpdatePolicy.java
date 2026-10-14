package com.workflowplatform.core.inboundwebhook.policy;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class WebhookEndpointUpdatePolicy {

  public void validateNotDeleted(WebhookEndpointEntity entity) {
    if (entity == null || entity.isDeleted()) {
      throw BusinessException.of(
          ErrorCode.WEBHOOK_ENDPOINT_NOT_FOUND, "Webhook endpoint không tồn tại.");
    }
  }

  public void validateUniqueName(boolean nameAlreadyExists) {
    if (nameAlreadyExists) {
      throw BusinessException.of(
          ErrorCode.WEBHOOK_ENDPOINT_NAME_EXISTS, "Đã tồn tại webhook endpoint khác với tên này.");
    }
  }
}
