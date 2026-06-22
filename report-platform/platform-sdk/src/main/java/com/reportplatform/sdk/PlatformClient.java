package com.reportplatform.sdk;

import com.reportplatform.sdk.config.PlatformConfig;
import com.reportplatform.sdk.domain.ProviderOperations;
import com.reportplatform.sdk.domain.ReportOperations;
import com.reportplatform.sdk.internal.HttpClient;

public class PlatformClient {
    private final HttpClient httpClient;
    private final ReportOperations reportOperations;
    private final ProviderOperations providerOperations;

    public PlatformClient(PlatformConfig config) {
        this.httpClient = new HttpClient(config);
        this.reportOperations = new ReportOperations(httpClient);
        this.providerOperations = new ProviderOperations(httpClient);
    }

    public ReportOperations reports() { return reportOperations; }
    public ProviderOperations providers() { return providerOperations; }
}
