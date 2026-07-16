package com.yourplatform.core.signal;

import com.yourplatform.core.signal.dto.BroadcastSignalRequest;
import com.yourplatform.core.signal.dto.BroadcastSignalResponse;

/**
 * Service contract for BPMN signal broadcasting (US-074).
 */
public interface SignalService {

    BroadcastSignalResponse broadcast(String environment, BroadcastSignalRequest request);
}