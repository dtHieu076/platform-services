package com.reportplatform.core.job;

import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobQueryService {

    private final JobRepository jobRepository;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     *
     * STEP 1: Build query with filters (tenantId, reportCode, status, from, to)
     * STEP 2: Count total items
     * STEP 3: Fetch paginated results
     * STEP 4: Map to JobSummaryResponse
     *
     * POST-CONDITIONS:
     * - Paginated job list is returned
     *
     * EXCEPTIONS:
     * - None
     */
    public PageResponse<JobSummaryResponse> listJobs(UUID tenantId, String reportCode,
                                                      String status, Instant from, Instant to,
                                                      int page, int pageSize) {
        throw new UnsupportedOperationException("pending");
    }
}
