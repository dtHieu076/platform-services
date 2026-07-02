package com.yourplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.core.incident.IncidentEntity;
import com.yourplatform.core.incident.IncidentRepository;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import com.yourplatform.core.job.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncidentRecordHandler {

    private final IncidentRepository incidentRepository;
    private final ProcessInstanceRepository processInstanceRepository;
    private final JobRepository jobRepository;

    public void handle(JsonNode record, String intent) {
        long incidentKey = record.path("key").asLong();
        JsonNode value = record.path("value");

        if ("CREATED".equals(intent)) {
            IncidentEntity incident = new IncidentEntity();
            incident.setZeebeIncidentKey(incidentKey);
            incident.setIncidentType(value.path("errorType").asText());
            incident.setIncidentMessage(value.path("errorMessage").asText());
            incident.setElementInstanceKey(value.path("elementInstanceKey").asLong());
            incident.setStatus("open");

            // createdAt thuộc BaseEntity nên sử dụng OffsetDateTime
            incident.setCreatedAt(OffsetDateTime.now());

            long processInstanceKey = value.path("processInstanceKey").asLong();
            processInstanceRepository.findByZeebeProcessInstanceKey(processInstanceKey)
                    .ifPresent(pi -> incident.setProcessInstanceId(pi.getId()));

            long jobKey = value.path("jobKey").asLong();
            if (jobKey > 0) {
                jobRepository.findByZeebeJobKey(jobKey).ifPresent(job -> {
                    incident.setJobId(job.getId());
                    incident.setTopicId(job.getTopicId());
                });
            }

            incidentRepository.save(incident);
            log.info("Synced New Incident {}", incidentKey);

        } else if ("RESOLVED".equals(intent)) {
            // Update DB cho incident đã được giải quyết
            incidentRepository.findAll().stream()
                    .filter(i -> Long.valueOf(incidentKey).equals(i.getZeebeIncidentKey()))
                    .findFirst()
                    .ifPresent(incident -> {
                        incident.setStatus("resolved");

                        // resolvedAt thuộc IncidentEntity được định nghĩa dạng Instant
                        incident.setResolvedAt(Instant.now());
                        incidentRepository.save(incident);
                        log.info("Synced Resolved Incident {}", incidentKey);
                    });
        }
    }
}