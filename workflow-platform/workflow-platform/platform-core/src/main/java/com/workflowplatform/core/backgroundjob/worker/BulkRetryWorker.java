package com.workflowplatform.core.backgroundjob.worker;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.incident.IncidentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulkRetryWorker {

    private final BackgroundJobRepository backgroundJobRepository;
    private final IncidentService incidentService;

    @Scheduled(fixedDelayString = "${platform.workers.bulk-retry.delay-ms:5000}")
    public void processJobs() {
        // Step 1: Fetch queued bulk retry background jobs
        List<BackgroundJobEntity> jobs = backgroundJobRepository.findByJobTypeAndStatus("bulk_retry", "queued");
        for (BackgroundJobEntity job : jobs) {
            try {
                // Step 2: Transition job state to running
                job.setStatus("running");
                job.setStartedAt(Instant.now());
                backgroundJobRepository.save(job);

                // Step 3: Extract payload metadata and authorization scopes
                Map<String, Object> payload = job.getPayload();
                UUID envId = UUID.fromString((String) payload.get("environmentId"));
                @SuppressWarnings("unchecked")
                Map<String, Object> filters = (Map<String, Object>) payload.get("filters");
                String note = (String) payload.get("note");

                @SuppressWarnings("unchecked")
                List<String> rawScopeTeamIds = (List<String>) payload.get("scopeTeamIds");
                List<UUID> scopeTeamIds = rawScopeTeamIds != null
                        ? rawScopeTeamIds.stream().map(UUID::fromString).toList()
                        : List.of();

                // Step 4: Execute background bulk retry process on DB and Zeebe
                incidentService.executeBackgroundBulkRetry(envId, filters, scopeTeamIds, note);

                // Step 5: Mark job state as successfully completed
                job.setStatus("completed");
                job.setResult(Map.of("message", "Bulk retry processed successfully"));
            } catch (Exception e) {
                // Step 6: Log processing exception and set job state to failed
                log.error("Failed to process bulk_retry job {}", job.getId(), e);
                job.setStatus("failed");
                job.setErrorMessage(e.getMessage());
            } finally {
                // Step 7: Apply completion timestamp and persist final state
                job.setCompletedAt(Instant.now());
                backgroundJobRepository.save(job);
            }
        }
    }
}