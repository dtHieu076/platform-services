package com.workflowplatform.sdk.api.transport;

/** SPI hook để module platform-sdk-spring chạy Jakarta Validation. */
public interface POJOValidator {
  void validate(Object pojo, String handlerName, Long jobKey);
}
