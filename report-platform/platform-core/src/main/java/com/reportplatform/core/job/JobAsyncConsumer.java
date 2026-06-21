package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobAsyncConsumer {

    private final JobService jobService;
    private final DataResolutionService dataResolutionService;
    private final RenderService renderService;
    private final RetryService retryService;

    @KafkaListener(topics = "report-request", groupId = "report-platform")
    public void processJob(String message) {
        throw new UnsupportedOperationException("pending");
    }
}
