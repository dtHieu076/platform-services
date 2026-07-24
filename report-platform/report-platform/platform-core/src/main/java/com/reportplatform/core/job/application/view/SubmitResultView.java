package com.reportplatform.core.job.application.view;

import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobStatus;

import java.util.UUID;

/**
 * Kết quả submit:
 *  - Nếu channel = SYNC và render xong ngay: status=COMPLETED + downloadUrl có sẵn.
 *  - Nếu channel = ASYNC: status=SUBMITTED, downloadUrl=null, client poll sau.
 */
public record SubmitResultView(
        UUID jobId,
        JobChannel channel,
        JobStatus status,
        String downloadUrl    // nullable — chỉ có khi SYNC completed
) {}
