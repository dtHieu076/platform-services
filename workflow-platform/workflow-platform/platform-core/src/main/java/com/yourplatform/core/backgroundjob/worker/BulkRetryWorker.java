package com.yourplatform.core.backgroundjob.worker;

import com.yourplatform.core.backgroundjob.BackgroundJobEntity;
import com.yourplatform.core.backgroundjob.BackgroundJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulkRetryWorker {

    private final BackgroundJobRepository backgroundJobRepository;

    @Scheduled(fixedDelayString = "5000000") // Chạy mỗi 5 giây
    public void processJobs() {
        List<BackgroundJobEntity> jobs = backgroundJobRepository.findByJobTypeAndStatus("bulk_retry", "queued");
        for (BackgroundJobEntity job : jobs) {
            try {
                job.setStatus("running");
                job.setStartedAt(Instant.now());
                backgroundJobRepository.save(job);

                // TODO: Gọi logic bulk retry thực tế từ IncidentService
                log.info("Processing bulk_retry job: {}", job.getId());

                job.setStatus("completed");
                job.setResult(Map.of("message", "Bulk retry processed successfully"));
            } catch (Exception e) {
                log.error("Failed to process bulk_retry job {}", job.getId(), e);
                job.setStatus("failed");
                job.setErrorMessage(e.getMessage());
            } finally {
                job.setCompletedAt(Instant.now());
                backgroundJobRepository.save(job);
            }
        }
    }
}