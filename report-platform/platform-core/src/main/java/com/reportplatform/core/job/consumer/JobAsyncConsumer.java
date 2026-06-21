package com.reportplatform.core.job.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.reportplatform.core.job.service.DataResolutionService;
import com.reportplatform.core.job.service.JobService;
import com.reportplatform.core.job.service.RenderService;
import com.reportplatform.core.job.service.RetryService;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobAsyncConsumer {

    private final JobService jobService;
    private final DataResolutionService dataResolutionService;
    private final RenderService renderService;
    private final RetryService retryService;

    /*
     * FUNCTION: processJob(String message) [@KafkaListener topic=report-request]
     * 
     * STEPS:
     * 1. Deserialize message → ReportJobCreatedEvent (extract jobId)
     * 2. Load job from reportJobRepository.findById(jobId)
     * → if absent, log error and ack (idempotency: job may have been cancelled)
     * 3. If job.status == CANCELLED: log and return (no-op)
     * 4. Call dataResolutionService.resolve(job)
     * 5. If data resolved synchronously (job now PROCESSING): call
     * renderService.render(job)
     * 6. On any exception: call retryService.scheduleRetry(job, type, exception);
     * ack to Kafka
     * (retry is managed by our own scheduler, not Kafka retry)
     * 
     * POST-CONDITIONS:
     * - Job pipeline advanced; errors routed to retryService
     * 
     * EXCEPTIONS:
     * - None propagated to Kafka (always ack to prevent infinite requeue)
     */
    @KafkaListener(topics = "report-request", groupId = "report-platform")
    public void processJob(String message) {
        throw new UnsupportedOperationException("pending");
    }
}
