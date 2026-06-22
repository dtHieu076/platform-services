package com.reportplatform.sdk.domain;

import com.reportplatform.sdk.internal.HttpClient;
import com.reportplatform.sdk.model.request.PushDataRequest;
import com.reportplatform.sdk.model.response.PushDataResponse;

public class ProviderOperations {
    private final HttpClient client;
    public ProviderOperations(HttpClient client) { this.client = client; }

    public PushDataResponse pushData(PushDataRequest request) {
        return client.post("/api/v1/provider/data", request, PushDataResponse.class);
    }
}
