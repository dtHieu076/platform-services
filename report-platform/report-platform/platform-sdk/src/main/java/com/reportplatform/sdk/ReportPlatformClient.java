package com.reportplatform.sdk;

import com.reportplatform.sdk.config.ReportPlatformConfig;
import com.reportplatform.sdk.domain.ProviderOperations;
import com.reportplatform.sdk.domain.ReportOperations;
import com.reportplatform.sdk.internal.HttpClient;

/**
 * Entry point client to interact with the report platform service.
 */
public class ReportPlatformClient {
    private final HttpClient httpClient;
    private final ReportOperations reportOperations;
    private final ProviderOperations providerOperations;

    public ReportPlatformClient(ReportPlatformConfig config) {
        this.httpClient = new HttpClient(config);
        this.reportOperations = new ReportOperations(httpClient);
        this.providerOperations = new ProviderOperations(httpClient);
    }

    public ReportOperations reports() {
        return reportOperations;
    }

    public ProviderOperations providers() {
        return providerOperations;
    }
}
