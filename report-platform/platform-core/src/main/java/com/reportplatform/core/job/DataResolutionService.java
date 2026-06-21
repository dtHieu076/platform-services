package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reportplatform.core.incomingdata.IncomingDataRepository;

@Service
@RequiredArgsConstructor
public class DataResolutionService {

    private final IncomingDataRepository incomingDataRepository;
    private final JobRepository jobRepository;
    // private final PullCallbackClient pullCallbackClient;
    // private final RetryService retryService;

    /**
     * PRE-CONDITIONS:
     * - Job exists and is PENDING
     * - Report definition has provider configured
     *
     * STEP 1: Check if data already pushed (correlationId match)
     * STEP 2: If found, mark resolved and transition to PROCESSING
     * STEP 3: If not found, transition to RESOLVING_DATA
     * STEP 4: If provider configured for PULL, invoke callback (UC-CORE-04)
     * STEP 5: If pull fails, schedule retry (UC-CORE-05)
     *
     * POST-CONDITIONS:
     * - Data is resolved or job is in RESOLVING_DATA/AWAITING_RETRY
     *
     * EXCEPTIONS:
     * - None (errors handled via retry/dead letter)
     */
    public void resolve(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Mark incoming data as claimed by job
     * STEP 2: Transition job to PROCESSING
     */
    @Transactional
    public void markResolved(ReportJobEntity job, String data) {
        throw new UnsupportedOperationException("pending");
    }
}
