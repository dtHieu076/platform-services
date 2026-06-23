package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.entity.ReportJobEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GenerateReportResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
    private ReportJobEntity.ChannelResolved channelResolved;
    private String statusCheckUrl;
    private ReportResultDto result;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReportResultDto {
        private String downloadUrl;
        private String outputFormat;
        private Long fileSizeBytes;
        private String expiresAt;
    }
}
