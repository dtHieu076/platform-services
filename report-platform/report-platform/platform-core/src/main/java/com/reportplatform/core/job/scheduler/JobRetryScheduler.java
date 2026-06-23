package com.reportplatform.core.job.scheduler;

import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.service.RetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobRetryScheduler {

    private final ReportJobRepository reportJobRepository;
    private final RetryService retryService;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollAwaitingRetry() {
        // Querying jobs awaiting retry
        Page<ReportJobEntity> page = reportJobRepository.findAwaitingRetry(Instant.now(), PageRequest.of(0, 50));
        
        for (ReportJobEntity job : page.getContent()) {
            try {
                log.info("JobRetryScheduler: Dispatching retry execution for job {}", job.getId());
                // Fallback attempt execution
                retryService.executeImmediately(job, RetryAttemptEntity.AttemptType.PULL);
            } catch (Exception e) {
                log.error("Failed to run retry loop for job {}", job.getId(), e);
            }
        }
    }
}
