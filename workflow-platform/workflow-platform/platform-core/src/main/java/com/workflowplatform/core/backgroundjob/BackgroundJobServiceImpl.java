package com.workflowplatform.core.backgroundjob;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.infrastructure.redis.cache.CacheService;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class BackgroundJobServiceImpl implements BackgroundJobService {

        private final BackgroundJobRepository backgroundJobRepository;
        private final AuthContextService authContextService;
        private final AuditLogWriter auditLogWriter;
        private final CacheService cacheService;
        private final BackgroundJobItemRepository backgroundJobItemRepository;

        @Override
        @Transactional(readOnly = true)
        public BackgroundJobResponse getById(UUID id) {
                BackgroundJobEntity entity = backgroundJobRepository.findById(id)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Background job not found"));

                // 1. Phục hồi các thuộc tính từ map result cũ bọc trong thực thể
                Map<String, Object> result = entity.getResult();
                int matchedCount = 0;
                int affectedCount = 0;
                int failedCount = 0;

                if (result != null) {
                        matchedCount = result.get("matchedCount") != null
                                        ? ((Number) result.get("matchedCount")).intValue()
                                        : 0;
                        affectedCount = result.get("affectedCount") != null
                                        ? ((Number) result.get("affectedCount")).intValue()
                                        : 0;
                        failedCount = result.get("failedCount") != null
                                        ? ((Number) result.get("failedCount")).intValue()
                                        : 0;
                } else if (entity.getPayload() != null
                                && entity.getPayload().get("instanceIds") instanceof List<?> list) {
                        matchedCount = list.size();
                }

                // 2. XỬ LÝ TIẾN ĐỘ THỜI GIAN THỰC QUA REDIS (Way 1 - Throttling Avoidance)
                int processedCount = entity.getProcessedCount();
                if ("running".equals(entity.getStatus())) {
                        String progressKey = "job:progress:" + id;
                        Long currentRedisCount = cacheService.get(progressKey, Long.class);
                        if (currentRedisCount != null) {
                                processedCount = currentRedisCount.intValue();
                        }
                }

                double progress = matchedCount > 0 ? (processedCount * 100.0 / matchedCount) : 0.0;
                progress = Math.min(100.0, Math.max(0.0, progress)); // Giới hạn biên an toàn [0.0 - 100.0]

                return BackgroundJobResponse.builder()
                                .id(entity.getId())
                                .jobType(entity.getJobType())
                                .status(entity.getStatus())
                                .matchedCount(matchedCount)
                                .affectedCount(affectedCount)
                                .failedCount(failedCount)
                                .progress(progress)
                                .errorMessage(entity.getErrorMessage())
                                .createdAt(entity.getCreatedAt())
                                .startedAt(entity.getStartedAt()) // Expose mốc thực chạy mới
                                .completedAt(entity.getCompletedAt())
                                .result(result) // Duy trì tương thích ngược
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        public StreamingResponseBody getJobLogCsvStream(UUID id) {
                // Kiểm tra an toàn sự tồn tại của Job
                BackgroundJobEntity job = backgroundJobRepository.findById(id)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Không tìm thấy tác vụ chạy nền"));

                // Sử dụng StreamingResponseBody để stream kết quả từ Database dạng tuần tự
                return outputStream -> {
                        try (var writer = new BufferedWriter(
                                        new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
                                        var itemStream = backgroundJobItemRepository.streamAllByBackgroundJobId(id)) {

                                // Ghi tiêu đề tệp
                                writer.write("itemId,itemKey,status,errorMessage,processedAt");
                                writer.newLine();

                                // Đọc tuần tự dữ liệu thông qua Stream Cursor của JDBC (Memory-friendly)
                                itemStream.forEach(item -> {
                                        try {
                                                writer.write(String.format("%s,%s,%s,%s,%s",
                                                                item.getId(),
                                                                item.getItemKey(),
                                                                item.getStatus(),
                                                                item.getErrorMessage() != null
                                                                                ? "\"" + item.getErrorMessage().replace(
                                                                                                "\"", "\"\"") + "\""
                                                                                : "",
                                                                item.getProcessedAt()));
                                                writer.newLine();
                                        } catch (Exception ex) {
                                                log.error("Lỗi khi ghi luồng CSV cho job item {}", item.getId(), ex);
                                        }
                                });
                                writer.flush();
                        }
                };
        }

        @Override
        @Transactional
        public void cancel(UUID id) {
                BackgroundJobEntity entity = backgroundJobRepository.findById(id)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Không tìm thấy tác vụ chạy nền"));

                if (!"queued".equals(entity.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED,
                                        "Chỉ có thể hủy tác vụ khi ở trạng thái Xếp hàng (queued)");
                }

                var currentUser = authContextService.requireCurrentUser();

                entity.setStatus("cancelled");
                entity.setCompletedAt(Instant.now());
                backgroundJobRepository.save(entity);

                auditLogWriter.write(null, "config.restore_cancel", "background_job", id.toString(),
                                entity.getJobType(),
                                null, java.util.Map.of("status", "cancelled"),
                                "Manual cancel triggered by user: " + currentUser.getEmail());
        }
}