package com.workflowplatform.core.backgroundjob.worker;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.infrastructure.redis.cache.CacheService;
import com.workflowplatform.core.backgroundjob.BackgroundJobItemEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobItemRepository;
import com.workflowplatform.core.processinstance.ProcessInstanceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulkTerminateWorker {

    private final BackgroundJobRepository backgroundJobRepository;
    private final BackgroundJobItemRepository backgroundJobItemRepository;
    private final ProcessInstanceService processInstanceService;
    private final CacheService cacheService;

    @Scheduled(fixedDelayString = "${platform.workers.bulk-terminate.delay-ms:5000}")
    public void processJobs() {
        List<BackgroundJobEntity> jobs = backgroundJobRepository.findByJobTypeAndStatus("bulk_terminate", "queued");
        for (BackgroundJobEntity job : jobs) {
            processOne(job);
        }
    }

    private void processOne(BackgroundJobEntity job) {
        String progressKey = "job:progress:" + job.getId();
        List<BackgroundJobItemEntity> itemLogBatch = new ArrayList<>();
        int affectedCount = 0;
        int failedCount = 0;

        try {
            // 1. Chuyển trạng thái sang Running để tránh tranh chấp luồng Scheduler
            job.setStatus("running");
            job.setStartedAt(Instant.now());
            backgroundJobRepository.save(job);

            Map<String, Object> payload = job.getPayload();
            UUID envId = UUID.fromString((String) payload.get("environmentId"));
            @SuppressWarnings("unchecked")
            List<String> rawIds = (List<String>) payload.get("instanceIds");
            List<UUID> instanceIds = rawIds.stream().map(UUID::fromString).toList();
            String reason = (String) payload.get("reason");
            Boolean notifyActiveWorkers = (Boolean) payload.get("notifyActiveWorkers");
            UUID terminatedBy = job.getCreatedBy();

            int totalInstances = instanceIds.size();
            log.info("Bắt đầu xử lý Bulk Terminate cho job {}, tổng số: {}", job.getId(), totalInstances);

            // Khởi tạo giá trị ban đầu cho bộ đếm Redis
            cacheService.set(progressKey, 0L, java.time.Duration.ofHours(2));

            // 2. Vòng lặp xử lý chính
            for (UUID instanceId : instanceIds) {
                BackgroundJobItemEntity itemLog = new BackgroundJobItemEntity();
                itemLog.setBackgroundJobId(job.getId());
                itemLog.setItemKey(instanceId.toString());

                try {
                    // Gọi nghiệp vụ xử lý thực thể trong một transaction REQUIRES_NEW độc lập
                    processInstanceService.terminateInNewTransaction(envId, instanceId, reason, terminatedBy,
                            notifyActiveWorkers);

                    itemLog.setStatus("success");
                    affectedCount++;
                } catch (Exception ex) {
                    log.error("Hủy thực thể {} thất bại trong lô", instanceId, ex);
                    itemLog.setStatus("failed");
                    itemLog.setErrorMessage(ex.getMessage());
                    failedCount++;
                }

                itemLog.setProcessedAt(Instant.now());
                itemLogBatch.add(itemLog);

                // Ghi nhận bộ đếm tiến trình nguyên tử thời gian thực lên Redis (Throttling
                // Avoidance)
                cacheService.increment(progressKey);

                // 3. Cơ chế Batch Insert (Ghi nhật ký theo lô 100 bản ghi) để giảm tải kết nối
                // DB
                if (itemLogBatch.size() >= 100) {
                    backgroundJobItemRepository.saveAll(itemLogBatch);
                    itemLogBatch.clear();
                }
            }

            // Ghi nốt những bản ghi còn sót lại trong hàng đợi
            if (!itemLogBatch.isEmpty()) {
                backgroundJobItemRepository.saveAll(itemLogBatch);
            }

            // 4. Đồng bộ hóa và ghi nhận kết quả cuối cùng vào PostgreSQL
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("matchedCount", totalInstances);
            result.put("affectedCount", affectedCount);
            result.put("failedCount", failedCount);

            job.setResult(result);
            job.setProcessedCount(totalInstances);
            job.setStatus("completed");
            log.info("Bulk terminate job {} hoàn thành: thành công={}, thất bại={}", job.getId(), affectedCount,
                    failedCount);

        } catch (Exception e) {
            log.error("Lỗi nghiêm trọng khi thực thi bulk terminate job {}", job.getId(), e);
            job.setStatus("failed");
            job.setErrorMessage(e.getMessage());
        } finally {
            // 5. Giải phóng tài nguyên và dọn dẹp khóa tạm trên Redis
            job.setCompletedAt(Instant.now());
            backgroundJobRepository.save(job);
            cacheService.evict(progressKey);
        }
    }
}