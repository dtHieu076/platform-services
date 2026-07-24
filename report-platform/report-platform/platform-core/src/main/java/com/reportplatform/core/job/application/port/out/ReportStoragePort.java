package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.JobId;

/**
 * Port lưu file output. Adapter dùng platform/storage (S3).
 */
public interface ReportStoragePort {
    /** Upload output → trả về storage key. */
    String upload(JobId jobId, byte[] content, String contentType);
}
