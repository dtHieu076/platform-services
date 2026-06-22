package com.reportplatform.sdk.model.request;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateReportRequest {
    private String reportCode;
    private String version;
    private JsonNode params;
    private String channel;
    private String outputFormat;
    private Integer expectedRecordCount;
    private Integer clientTimeoutMs;
    private DeliveryPreference deliveryPreference;
}
