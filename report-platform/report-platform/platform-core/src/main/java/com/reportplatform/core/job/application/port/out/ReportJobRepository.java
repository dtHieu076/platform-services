package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;

import java.util.Optional;

public interface ReportJobRepository {
    Optional<ReportJob> findById(JobId id);
    ReportJob save(ReportJob job);
}
