package com.reportplatform.core.job.dispatcher;

import com.reportplatform.core.infrastructure.kafka.KafkaProducerService;
import com.reportplatform.core.job.entity.ReportJobEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncJobDispatcher {

    private final KafkaProducerService kafkaProducerService;

    public void submit(ReportJobEntity job) {
        log.info("Submitting job {} to async processing queue", job.getId());
        
        Map<String, Object> event = new HashMap<>();
        event.put("jobId", job.getId().toString());
        event.put("tenantId", job.getTenant().getId().toString());
        event.put("reportCode", job.getReportDefinitionVersion().getReportDefinition().getReportCode());

        kafkaProducerService.send("report-request", event);
    }

    public void resume(ReportJobEntity job) {
        log.info("Resuming suspended processing for job {}", job.getId());
        submit(job);
    }
}
