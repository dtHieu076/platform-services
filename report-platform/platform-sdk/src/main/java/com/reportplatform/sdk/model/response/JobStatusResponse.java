package com.reportplatform.sdk.model.response;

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
public class JobStatusResponse {
    private UUID reportRequestId;
    private String status;
    private String channelResolved;
    private Instant createdAt;
    private Instant startedAt;
    private Instant completedAt;
    private ReportResult result;
    private String failureReason;
    private DeadLetterInfo deadLetterInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeadLetterInfo {
        private String failedStep;
        private Short attemptCount;
        private String lastErrorMessage;
    }
}
