package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class JobRetryScheduler {

    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollAwaitingRetry() {
        throw new UnsupportedOperationException("pending");
    }
}
