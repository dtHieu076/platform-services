package com.workflowplatform.sdk.client.message;

import com.workflowplatform.sdk.dto.message.PublishMessageRequest;
import com.workflowplatform.sdk.dto.message.PublishMessageResponse;

public interface MessageOperations {
  PublishMessageResponse publish(PublishMessageRequest request);
}
