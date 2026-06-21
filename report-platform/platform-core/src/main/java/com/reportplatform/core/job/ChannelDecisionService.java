package com.reportplatform.core.job;

import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChannelDecisionService {

    // private final PlatformConfigService platformConfigService;

    /**
     * PRE-CONDITIONS:
     * - Channel is AUTO
     * - Report definition version has template complexity and subReportCount
     *
     * STEP 1: Check signal priority order (5 signals):
     *   1. expectedRecordCount > threshold -> KAFKA
     *   2. templateComplexity HIGH or subReportCount > 3 -> KAFKA
     *   3. clientTimeoutMs < estimated render time -> KAFKA
     *   4. channelDefault = ASYNC -> KAFKA
     *   5. channelDefault = SYNC -> HTTP (default)
     * STEP 2: Return resolved channel and reason
     *
     * POST-CONDITIONS:
     * - Channel is resolved to HTTP or KAFKA
     *
     * EXCEPTIONS:
     * - None
     */
    public ChannelDecisionResult decide(ReportDefinitionVersionEntity version, GenerateReportRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    public static class ChannelDecisionResult {
        public final ReportJobEntity.ChannelResolved channel;
        public final String reason;

        public ChannelDecisionResult(ReportJobEntity.ChannelResolved channel, String reason) {
            this.channel = channel;
            this.reason = reason;
        }
    }
}
