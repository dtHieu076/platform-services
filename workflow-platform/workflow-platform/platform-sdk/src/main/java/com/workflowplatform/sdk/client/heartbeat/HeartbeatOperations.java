package com.workflowplatform.sdk.client.heartbeat;

import com.workflowplatform.sdk.dto.heartbeat.HeartbeatRequest;
import com.workflowplatform.sdk.dto.heartbeat.HeartbeatResponse;

/**
 * Heartbeat / lock-extension API surface (US-048).
 *
 * <p>
 * Accessed via {@code client.heartbeat()}. The SDK's built-in
 * {@code HeartbeatLoop} (Vòng 6) calls this periodically to keep the
 * worker registration alive and to extend the deadline of active jobs;
 * end-user code rarely needs to call it directly.
 */
public interface HeartbeatOperations {

    /**
     * Sends a heartbeat to the Platform.
     *
     * @param request non-null; {@code workerId} is mandatory,
     *                {@code activeJobKeys} may be null or empty when
     *                the worker has no in-flight jobs to extend
     * @return the acknowledgement, including the number of deadlines
     *         extended and whether the worker must re-register
     */
    HeartbeatResponse send(HeartbeatRequest request);
}
