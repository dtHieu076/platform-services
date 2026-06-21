package com.reportplatform.core.job.service;

import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.platformconfig.PlatformConfigService;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChannelDecisionService {

    private final PlatformConfigService platformConfigService;

    private static final String RECORD_COUNT_THRESHOLD_CONFIG_KEY = "channel.threshold.record-count";
    private static final int DEFAULT_RECORD_COUNT_THRESHOLD = 1000;

    private static final int SUB_REPORT_COUNT_THRESHOLD = 3;

    /**
     * Bảng tra "estimated render time" (ms) theo templateComplexity — theo đề
     * xuất đã chốt trong logic-contracts.txt Q2: ước tính động hợp lý hơn 1
     * hằng số duy nhất, vì thời gian render thực tế phụ thuộc độ phức tạp
     * template. Dùng MEDIUM (3000ms) làm fallback khi templateComplexity null
     * (entity field này nullable).
     */
    private static final Map<ReportDefinitionVersionEntity.TemplateComplexity, Integer> ESTIMATED_RENDER_TIME_MS;

    static {
        Map<ReportDefinitionVersionEntity.TemplateComplexity, Integer> map = new EnumMap<>(
                ReportDefinitionVersionEntity.TemplateComplexity.class);
        map.put(ReportDefinitionVersionEntity.TemplateComplexity.LOW, 1000);
        map.put(ReportDefinitionVersionEntity.TemplateComplexity.MEDIUM, 3000);
        map.put(ReportDefinitionVersionEntity.TemplateComplexity.HIGH, 8000);
        ESTIMATED_RENDER_TIME_MS = java.util.Collections.unmodifiableMap(map);
    }

    private static final int DEFAULT_ESTIMATED_RENDER_TIME_MS = 3000; // MEDIUM fallback

    /**
     * FUNCTION: decide(ReportDefinitionVersionEntity version, GenerateReportRequest
     * request)
     *
     * PRE-CONDITIONS:
     * - request.channelRequested == AUTO (caller must enforce; bypassed for
     * SYNC/ASYNC)
     * - version is not null
     *
     * STEPS:
     * 1. Signal 1: if request.expectedRecordCount > threshold (default 1000, from
     * platformConfigService.getIntValue("channel.threshold.record-count", null))
     * -> return KAFKA, reason="HIGH_RECORD_COUNT"
     * 2. Signal 2: if version.templateComplexity == HIGH or version.subReportCount
     * > 3
     * -> return KAFKA, reason="COMPLEX_TEMPLATE"
     * 3. Signal 3: if request.clientTimeoutMs < estimated render time (looked up by
     * templateComplexity; MEDIUM/3000ms fallback if null)
     * -> return KAFKA, reason="CLIENT_TIMEOUT_TOO_SHORT"
     * 4. Signal 4: if version.channelDefault == ASYNC -> return KAFKA,
     * reason="DEFINITION_DEFAULT_ASYNC"
     * 5. Signal 5 (fallback): return HTTP, reason="DEFAULT_SYNC"
     *
     * POST-CONDITIONS:
     * - Returns a ChannelDecisionResult(channel, reason) — never null
     *
     * EXCEPTIONS:
     * - None
     */
    public ChannelDecisionResult decide(ReportDefinitionVersionEntity version, GenerateReportRequest request) {

        // Signal 1: high expected record count
        Integer threshold = platformConfigService.getIntValue(RECORD_COUNT_THRESHOLD_CONFIG_KEY, null);
        int effectiveThreshold = threshold != null ? threshold : DEFAULT_RECORD_COUNT_THRESHOLD;
        if (request.getExpectedRecordCount() != null && request.getExpectedRecordCount() > effectiveThreshold) {
            return new ChannelDecisionResult(ReportJobEntity.ChannelResolved.ASYNC, "HIGH_RECORD_COUNT");
        }

        // Signal 2: complex template
        boolean isHighComplexity = version
                .getTemplateComplexity() == ReportDefinitionVersionEntity.TemplateComplexity.HIGH;
        boolean hasManySubReports = version.getSubReportCount() != null
                && version.getSubReportCount() > SUB_REPORT_COUNT_THRESHOLD;
        if (isHighComplexity || hasManySubReports) {
            return new ChannelDecisionResult(ReportJobEntity.ChannelResolved.ASYNC, "COMPLEX_TEMPLATE");
        }

        // Signal 3: client timeout too short for estimated render time
        int estimatedRenderTimeMs = ESTIMATED_RENDER_TIME_MS.getOrDefault(
                version.getTemplateComplexity(), DEFAULT_ESTIMATED_RENDER_TIME_MS);
        if (request.getClientTimeoutMs() != null && request.getClientTimeoutMs() < estimatedRenderTimeMs) {
            return new ChannelDecisionResult(ReportJobEntity.ChannelResolved.ASYNC, "CLIENT_TIMEOUT_TOO_SHORT");
        }

        // Signal 4: definition-level default is ASYNC
        if (version.getChannelDefault() == ReportDefinitionVersionEntity.ChannelDefault.ASYNC) {
            return new ChannelDecisionResult(ReportJobEntity.ChannelResolved.ASYNC, "DEFINITION_DEFAULT_ASYNC");
        }

        // Signal 5: fallback
        return new ChannelDecisionResult(ReportJobEntity.ChannelResolved.SYNC, "DEFAULT_SYNC");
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

/*
 * Các điểm cần bạn lưu ý / xác nhận:
 * 
 * ChannelDecisionResult.channel dùng ReportJobEntity.ChannelResolved
 * (SYNC/ASYNC) thay vì KAFKA/HTTP/như trong comment Javadoc gốc
 * ("return KAFKA", "return HTTP") — vì ReportJobEntity.ChannelResolved chỉ định
 * nghĩa 2 giá trị SYNC, ASYNC (đã xem ở entity thật trước đó), không có
 * KAFKA/HTTP. Tôi map: KAFKA → ASYNC, HTTP → SYNC. Đây là điều hiển nhiên về
 * mặt kỹ thuật (entity không có giá trị nào khác để chọn), nhưng cần bạn xác
 * nhận đúng ý đồ — "KAFKA" trong comment Javadoc là cách gọi tắt cho kênh bất
 * đồng bộ, "HTTP" là đồng bộ.
 * PlatformConfigService chưa code (vẫn pending) — getIntValue() sẽ throw
 * UnsupportedOperationException khi gọi thật, giống các chỗ khác đã gặp.
 * ESTIMATED_RENDER_TIME_MS build bằng static initializer, theo đúng pattern
 * hiệu năng đã áp dụng ở VALID_TRANSITIONS trong JobService.
 * Migration SQL tôi viết ở trên là gợi ý, chưa biết tool migration thật của bạn
 * là gì (Flyway? Liquibase?) hay quy ước đặt tên file ra sao — bạn cần đổi tên
 * file theo đúng convention đang dùng trong project.
 */