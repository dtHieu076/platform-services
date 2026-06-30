package com.workflow_platform.sdk.model.request;

import lombok.Builder;
import lombok.Value;
import java.util.Map;

@Value
@Builder
public class StartProcessInstanceRequest {
    String processKey;
    String businessKey;
    Map<String, Object> variables;
    String callerReference;
}
