package com.workflowplatform.core.signal;

import com.workflowplatform.core.signal.dto.BroadcastSignalRequest;
import com.workflowplatform.core.signal.dto.BroadcastSignalResponse;

/**
 * Service contract for BPMN signal broadcasting (US-074).
 */
public interface SignalService {

    BroadcastSignalResponse broadcast(String environment, BroadcastSignalRequest request);
}