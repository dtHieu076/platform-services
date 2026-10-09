package com.workflowplatform.sdk.client.process;

import com.workflowplatform.sdk.dto.process.CancelInstanceRequest;
import com.workflowplatform.sdk.dto.process.CancelInstanceResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceDetailResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceHistoryResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceResponse;
import com.workflowplatform.sdk.dto.process.StartProcessInstanceRequest;

public interface ProcessInstanceOperations {

  ProcessInstanceResponse start(StartProcessInstanceRequest request);

  ProcessInstanceDetailResponse get(String instanceId);

  CancelInstanceResponse cancel(String instanceId, CancelInstanceRequest request);

  String getBpmnXml(String instanceId);

  ProcessInstanceHistoryResponse getHistory(String instanceId);
}
