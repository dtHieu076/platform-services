package com.reportplatform.core.incomingdata;

import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reportplatform.core.job.ReportJobEntity;

@Service
@RequiredArgsConstructor
public class IncomingDataService {

    private final IncomingDataRepository incomingDataRepository;

    /**
     * STEP 1: Save incoming data with TTL (1 hour default)
     * STEP 2: Return saved entity
     */
    @Transactional
    public IncomingDataEntity save(IncomingDataEntity data) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Find unclaimed data by correlationId where expiresAt > now()
     * STEP 2: Return Optional
     */
    public java.util.Optional<IncomingDataEntity> findWaitingByCorrelationId(String correlationId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Update claimed_by_job_id for the data
     */
    @Transactional
    public void markResolved(UUID dataId, ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
