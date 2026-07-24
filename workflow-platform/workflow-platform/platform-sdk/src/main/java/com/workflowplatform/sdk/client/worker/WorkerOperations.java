package com.workflowplatform.sdk.client.worker;

import com.workflowplatform.sdk.dto.worker.RegisterWorkerRequest;
import com.workflowplatform.sdk.dto.worker.RegisterWorkerResponse;

/**
 * Worker registration API surface (US-043).
 *
 * <p>
 * Accessed via {@code client.worker()}. Every worker must call
 * {@link #register(RegisterWorkerRequest)} once before it can fetch
 * jobs, and re-register whenever a heartbeat response signals
 * {@code requiresReregister = true} (US-048).
 */
public interface WorkerOperations {

    /**
     * Registers a worker with the Platform, receiving back the effective
     * set of topics granted and rejected (US-043).
     *
     * @param request non-null request; the {@code workerId} and
     *                {@code topicNames} fields are mandatory
     * @return the platform-side registration record
     * @throws com.workflowplatform.sdk.api.exception.PlatformAuthException
     *                                                                  if the API
     *                                                                  key is
     *                                                                  invalid or
     *                                                                  the service
     *                                                                  is not
     *                                                                  authorized
     * @throws com.workflowplatform.sdk.api.exception.PlatformException
     *                                                                  on any other
     *                                                                  failure
     */
    RegisterWorkerResponse register(RegisterWorkerRequest request);
}