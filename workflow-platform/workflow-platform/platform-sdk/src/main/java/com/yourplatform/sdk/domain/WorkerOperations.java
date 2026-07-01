package com.yourplatform.sdk.domain;

import com.yourplatform.sdk.model.request.RegisterWorkerRequest;
import com.yourplatform.sdk.model.response.RegisterWorkerResponse;

public interface WorkerOperations {
    RegisterWorkerResponse register(RegisterWorkerRequest request);
}
