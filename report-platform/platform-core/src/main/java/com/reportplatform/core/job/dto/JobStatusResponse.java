package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.entity.ReportJobEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JobStatusResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
    private ReportJobEntity.ChannelResolved channelResolved;
    private Instant createdAt;
    private Instant startedAt;
    private Instant completedAt;
    private ResultDto result;
    private String failureReason;
    private DeadLetterInfoDto deadLetterInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResultDto {
        private String downloadUrl;
        private String expiresAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeadLetterInfoDto {
        private String failedStep;
        private Short attemptCount;
        private String lastErrorMessage;
    }
}
