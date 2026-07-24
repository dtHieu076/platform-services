package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;

import java.time.Instant;
import java.util.Objects;

/**
 * Aggregate riêng (1-1 với ReportJob) — lưu kết quả render.
 *
 * <p>Tách khỏi ReportJob vì:
 * <ul>
 *   <li>Lifecycle khác: result có thể bị cleanup (xoá file + row) sau retention period,
 *       trong khi job metadata giữ lâu hơn để audit.</li>
 *   <li>ReportResult tham chiếu jobId nhưng là aggregate độc lập.</li>
 * </ul>
 */
public final class ReportResult extends AggregateRoot {

    private final JobId jobId;
    private final ResultStorageRef storageRef;
    private final OutputFormat outputFormat;
    private final Instant renderedAt;
    private final Instant expiresAt;   // sau thời điểm này, cleanup scheduler xoá file

    private ReportResult(JobId jobId, ResultStorageRef storageRef, OutputFormat outputFormat,
                         Instant renderedAt, Instant expiresAt) {
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.storageRef = Objects.requireNonNull(storageRef, "storageRef");
        this.outputFormat = Objects.requireNonNull(outputFormat, "outputFormat");
        this.renderedAt = Objects.requireNonNull(renderedAt, "renderedAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public static ReportResult create(JobId jobId, ResultStorageRef ref, OutputFormat format,
                                      Instant expiresAt) {
        return new ReportResult(jobId, ref, format, Instant.now(), expiresAt);
    }

    public static ReportResult reconstitute(JobId jobId, ResultStorageRef ref, OutputFormat format,
                                            Instant renderedAt, Instant expiresAt) {
        return new ReportResult(jobId, ref, format, renderedAt, expiresAt);
    }

    public boolean isExpired(Instant now) { return !now.isBefore(expiresAt); }

    public JobId jobId() { return jobId; }
    public ResultStorageRef storageRef() { return storageRef; }
    public OutputFormat outputFormat() { return outputFormat; }
    public Instant renderedAt() { return renderedAt; }
    public Instant expiresAt() { return expiresAt; }
}
