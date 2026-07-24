package com.reportplatform.core.job.infrastructure.persistence.mapper;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.OutputFormat;
import com.reportplatform.core.job.domain.model.ReportResult;
import com.reportplatform.core.job.domain.model.ResultStorageRef;
import com.reportplatform.core.job.infrastructure.persistence.entity.ReportResultJpaEntity;

import java.util.UUID;

public final class ReportResultJpaMapper {
    private ReportResultJpaMapper() {}

    public static ReportResultJpaEntity toJpa(ReportResult r) {
        ReportResultJpaEntity e = new ReportResultJpaEntity();
        // job_id là 1-1; nếu đã tồn tại row thì cần reuse id — adapter xử lý.
        e.setId(UUID.randomUUID());
        e.setJobId(r.jobId().value());
        e.setStorageKey(r.storageRef().storageKey());
        e.setSizeBytes(r.storageRef().sizeBytes());
        e.setContentType(r.storageRef().contentType());
        e.setChecksum(r.storageRef().checksum());
        e.setOutputFormat(r.outputFormat().name());
        e.setRenderedAt(r.renderedAt());
        e.setExpiresAt(r.expiresAt());
        return e;
    }

    public static ReportResult toDomain(ReportResultJpaEntity e) {
        ResultStorageRef ref = new ResultStorageRef(
                e.getStorageKey(), e.getSizeBytes(), e.getContentType(), e.getChecksum());
        return ReportResult.reconstitute(
                JobId.of(e.getJobId()),
                ref,
                OutputFormat.valueOf(e.getOutputFormat()),
                e.getRenderedAt(),
                e.getExpiresAt()
        );
    }
}
