package com.yourplatform.sdk.domain;

import com.yourplatform.sdk.model.request.StartProcessInstanceRequest;
import com.yourplatform.sdk.model.response.ProcessInstanceDetailResponse;
import com.yourplatform.sdk.model.response.ProcessInstanceResponse;

public interface ProcessInstanceOperations {
    ProcessInstanceResponse start(StartProcessInstanceRequest request);

    ProcessInstanceDetailResponse get(String instanceId);
}
