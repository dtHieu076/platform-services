package com.yourplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.core.job.JobEntity;
import com.yourplatform.core.job.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobRecordHandler {

    private final JobRepository jobRepository;

    public void handle(JsonNode record, String intent) {
        long jobKey = record.path("key").asLong();
        JsonNode value = record.path("value");

        // Tìm JobEntity đã có (có thể tạo từ Gateway ActivateJob) hoặc tạo mới
        JobEntity job = jobRepository.findByZeebeJobKey(jobKey).orElseGet(JobEntity::new);
        job.setZeebeJobKey(jobKey);
        job.setActivityId(value.path("elementId").asText());

        switch (intent) {
            case "CREATED":
                if (job.getStatus() == null)
                    job.setStatus("pending");
                break;
            case "COMPLETED":
                job.setStatus("completed");
                job.setCompletedAt(Instant.now());
                break;
            case "FAILED":
                job.setStatus("failed");
                job.setRetryRemaining(value.path("retries").asInt());
                job.setErrorMessage(value.path("errorMessage").asText());
                break;
            case "CANCELED":
                job.setStatus("failed");
                break;
            case "ERROR_THROWN":
                job.setStatus("bpmn_error_thrown");
                job.setCompletedAt(Instant.now());
                break;
        }

        // updatedAt thuộc BaseEntity nên sử dụng OffsetDateTime
        job.setUpdatedAt(OffsetDateTime.now());
        jobRepository.save(job);
        log.debug("Synced Job {}: {}", jobKey, intent);
    }
}