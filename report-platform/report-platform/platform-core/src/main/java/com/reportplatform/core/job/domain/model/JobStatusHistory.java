package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * Entity con ghi lại 1 lần chuyển trạng thái của job (audit trail nội bộ aggregate).
 * Immutable — append-only.
 */
public record JobStatusHistory(
        JobStatus fromStatus,   // nullable khi khởi tạo (null -> SUBMITTED)
        JobStatus toStatus,
        String note,
        Instant changedAt
) implements ValueObject {

    public JobStatusHistory {
        Objects.requireNonNull(toStatus, "toStatus");
        Objects.requireNonNull(changedAt, "changedAt");
    }

    public static JobStatusHistory of(JobStatus from, JobStatus to, String note) {
        return new JobStatusHistory(from, to, note, Instant.now());
    }
}
