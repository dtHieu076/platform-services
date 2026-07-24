package com.reportplatform.core.job.domain.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái vòng đời của ReportJob.
 *
 * <pre>
 * SUBMITTED ─▶ RESOLVING_DATA ─▶ RENDERING ─▶ COMPLETED
 *     │             │               │
 *     │             │               └─▶ FAILED ─▶ (retry) RESOLVING_DATA
 *     │             └─▶ FAILED
 *     ├─▶ CANCELLED (từ SUBMITTED/RESOLVING_DATA/RENDERING nếu cho phép)
 *     └─▶ FAILED
 * FAILED ─▶ DEAD_LETTER (khi hết số lần retry)
 * </pre>
 */
public enum JobStatus {
    SUBMITTED,
    RESOLVING_DATA,
    RENDERING,
    COMPLETED,
    FAILED,
    CANCELLED,
    DEAD_LETTER;

    private static final Set<JobStatus> TERMINAL =
            EnumSet.of(COMPLETED, CANCELLED, DEAD_LETTER);

    public boolean isTerminal() { return TERMINAL.contains(this); }

    public boolean canRetry() { return this == FAILED; }

    public boolean canCancel() {
        return this == SUBMITTED || this == RESOLVING_DATA || this == RENDERING;
    }
}
