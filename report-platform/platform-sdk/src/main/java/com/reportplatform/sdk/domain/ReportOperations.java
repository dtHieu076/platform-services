package com.reportplatform.sdk.domain;

import com.reportplatform.sdk.internal.HttpClient;
import com.reportplatform.sdk.model.request.GenerateReportRequest;
import com.reportplatform.sdk.model.response.GenerateReportResponse;
import com.reportplatform.sdk.model.response.JobStatusResponse;
import com.reportplatform.sdk.model.response.CancelJobResponse;
import com.reportplatform.sdk.model.response.DownloadUrlResponse;
import java.util.UUID;

public class ReportOperations {
    private final HttpClient client;
    public ReportOperations(HttpClient client) { this.client = client; }

    public GenerateReportResponse generate(GenerateReportRequest request) {
        return client.post("/api/v1/reports/generate", request, GenerateReportResponse.class);
    }
    public JobStatusResponse getStatus(UUID reportRequestId) {
        return client.get("/api/v1/reports/jobs/" + reportRequestId, JobStatusResponse.class);
    }
    public CancelJobResponse cancel(UUID reportRequestId) {
        return client.post("/api/v1/reports/jobs/" + reportRequestId + "/cancel", null, CancelJobResponse.class);
    }
    public DownloadUrlResponse refreshDownloadUrl(UUID reportRequestId) {
        return client.get("/api/v1/reports/jobs/" + reportRequestId + "/download-url", DownloadUrlResponse.class);
    }
}
