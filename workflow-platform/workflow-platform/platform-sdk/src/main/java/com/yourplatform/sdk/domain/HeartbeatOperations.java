package com.yourplatform.sdk.domain;

import com.yourplatform.sdk.model.request.HeartbeatRequest;
import com.yourplatform.sdk.model.response.HeartbeatResponse;

public interface HeartbeatOperations {
    HeartbeatResponse send(HeartbeatRequest request);
}
