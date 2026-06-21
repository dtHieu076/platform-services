package com.reportplatform.core.job;

import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.DeadLetterSummaryResponse;
import com.reportplatform.core.job.dto.DiscardDeadLetterResponse;
import com.reportplatform.core.job.dto.RetryDeadLetterResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final DeadLetterRepository deadLetterRepository;
    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    // private final AuditLogService auditLogService;
    // private final RetryService retryService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     *
     * STEP 1: Build query with status filter
     * STEP 2: Fetch paginated results
     * STEP 3: Map to DeadLetterSummaryResponse
     *
     * POST-CONDITIONS:
     * - Paginated dead letter list is returned
     */
    public PageResponse<DeadLetterSummaryResponse> listDeadLetters(DeadLetterRecordEntity.DeadLetterStatus status,
                                                                    int page, int pageSize) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Dead letter exists
     * - Dead letter is PENDING_REVIEW
     *
     * STEP 1: Find dead letter -> throw 404 NOT_FOUND
     * STEP 2: Check status PENDING_REVIEW -> throw 409 ALREADY_RESOLVED
     * STEP 3: Reset retry counter
     * STEP 4: Transition job to AWAITING_RETRY
     * STEP 5: Mark dead letter as RETRIED
     * STEP 6: Execute failed step immediately
     * STEP 7: Record audit log
     *
     * POST-CONDITIONS:
     * - Job is in AWAITING_RETRY
     * - Dead letter status is RETRIED
     *
     * EXCEPTIONS:
     * - DLQ_001: Dead letter not found (404 NOT_FOUND)
     * - DLQ_002: Already resolved (409 ALREADY_RESOLVED)
     */
    @Transactional
    public RetryDeadLetterResponse retryDeadLetter(UUID dlqId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Dead letter exists
     * - Dead letter is PENDING_REVIEW
     *
     * STEP 1: Find dead letter -> throw 404 NOT_FOUND
     * STEP 2: Check status PENDING_REVIEW -> throw 409 ALREADY_RESOLVED
     * STEP 3: Transition job to FAILED
     * STEP 4: Mark dead letter as DISCARDED with reason
     * STEP 5: Record audit log
     *
     * POST-CONDITIONS:
     * - Job status is FAILED
     * - Dead letter status is DISCARDED
     *
     * EXCEPTIONS:
     * - DLQ_003: Already resolved (409 ALREADY_RESOLVED)
     */
    @Transactional
    public DiscardDeadLetterResponse discardDeadLetter(UUID dlqId, String discardReason) {
        throw new UnsupportedOperationException("pending");
    }
}
