package com.reportplatform.core.job.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.service.DataResolutionService;
import com.reportplatform.core.job.service.RenderService;
import com.reportplatform.core.job.service.RetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobAsyncConsumer {

    private final ReportJobRepository reportJobRepository;
    private final DataResolutionService dataResolutionService;
    private final RenderService renderService;
    private final RetryService retryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "report-request", groupId = "report-platform")
    public void processJob(String message) {
        UUID jobId = null;
        try {
            JsonNode root = objectMapper.readTree(message);
            jobId = UUID.fromString(root.get("jobId").asText());
        } catch (Exception e) {
            log.error("Failed to parse incoming Kafka message payload: {}", message, e);
            return;
        }

        ReportJobEntity job = reportJobRepository.findById(jobId).orElse(null);
        if (job == null) {
            log.warn("Job record {} not found in database. Message skipped.", jobId);
            return;
        }

        if (job.getStatus() == ReportJobEntity.JobStatus.CANCELLED) {
            log.info("Job {} was cancelled prior to queue consumption. Execution aborted.", jobId);
            return;
        }

        // Execute data resolution and render phases
        try {
            dataResolutionService.resolve(job);
            
            // Re-fetch managed job reference state
            if (job.getStatus() == ReportJobEntity.JobStatus.PROCESSING) {
                renderService.render(job);
            }
        } catch (Exception e) {
            log.error("Transient error encountered during async execution of job {}", job.getId(), e);
            // Default retry type to PULL as resolution errors are the primary transient risk
            retryService.scheduleRetry(job, com.reportplatform.core.job.entity.RetryAttemptEntity.AttemptType.PULL, e);
        }
    }
}
