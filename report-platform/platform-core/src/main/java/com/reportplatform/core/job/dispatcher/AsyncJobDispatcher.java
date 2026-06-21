package com.reportplatform.core.job.dispatcher;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.reportplatform.core.job.entity.ReportJobEntity;

@Service
@RequiredArgsConstructor
public class AsyncJobDispatcher {

    // private final KafkaProducerService kafkaProducerService;

    /**
     * PRE-CONDITIONS:
     * - Channel resolved = KAFKA
     * - Job is PENDING
     *
     * STEP 1: Publish ReportJobCreatedEvent to Kafka
     * STEP 2: Update job status
     *
     * POST-CONDITIONS:
     * - Job is submitted to Kafka for async processing
     */
    public void submit(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Resume processing of job (called after data resolved or retry)
     */
    public void resume(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
