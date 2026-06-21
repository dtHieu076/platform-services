package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.job.entity.ReportJobEntity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateReportRequest {

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    private String version;

    @NotNull(message = "params is required")
    private JsonNode params;

    @Builder.Default
    private ReportJobEntity.ChannelRequested channel = ReportJobEntity.ChannelRequested.AUTO;

    private String outputFormat;

    private Integer expectedRecordCount;

    private Integer clientTimeoutMs;

    private DeliveryPreference deliveryPreference;
}
