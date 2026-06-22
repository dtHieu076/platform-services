package com.reportplatform.sdk.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateReportResponse {
    private UUID reportRequestId;
    private String status;
    private String channelResolved;
    private String statusCheckUrl;
    private ReportResult result;
}
