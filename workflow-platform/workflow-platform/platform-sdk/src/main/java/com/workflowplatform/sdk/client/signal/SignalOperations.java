package com.workflowplatform.sdk.client.signal;

import com.workflowplatform.sdk.dto.signal.BroadcastSignalRequest;
import com.workflowplatform.sdk.dto.signal.BroadcastSignalResponse;

public interface SignalOperations {
  BroadcastSignalResponse broadcast(BroadcastSignalRequest request);
}
