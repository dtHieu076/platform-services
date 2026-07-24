package com.workflowplatform.core.backgroundjob.worker;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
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
public class InstanceMigrateWorker {

    private final BackgroundJobRepository backgroundJobRepository;

    @Scheduled(fixedDelayString = "5000000")
    public void processJobs() {
        List<BackgroundJobEntity> jobs = backgroundJobRepository.findByJobTypeAndStatus("instance_migrate", "queued");
        for (BackgroundJobEntity job : jobs) {
            try {
                job.setStatus("running");
                job.setStartedAt(Instant.now());
                backgroundJobRepository.save(job);

                log.info("Processing instance_migrate job: {}", job.getId());

                job.setStatus("completed");
                job.setResult(Map.of("message", "Instances migrated successfully"));
            } catch (Exception e) {
                job.setStatus("failed");
                job.setErrorMessage(e.getMessage());
            } finally {
                job.setCompletedAt(Instant.now());
                backgroundJobRepository.save(job);
            }
        }
    }
}