package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportResult;

import java.util.Optional;

public interface ReportResultRepository {
    Optional<ReportResult> findByJobId(JobId jobId);
    ReportResult save(ReportResult result);
}
