package com.reportplatform.core.job.domain.service;

import com.reportplatform.core.job.domain.model.JobStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Domain Service — bảng chuyển trạng thái hợp lệ của ReportJob.
 *
 * <p>§14 — thuần policy: chỉ có static method + static map hằng, KHÔNG có field kiểu Port,
 * KHÔNG gọi port. Stateless.
 */
public final class JobStateMachine {

    private JobStateMachine() {}

    private static final Map<JobStatus, Set<JobStatus>> VALID_TRANSITIONS = new EnumMap<>(JobStatus.class);

    static {
        VALID_TRANSITIONS.put(JobStatus.SUBMITTED, EnumSet.of(
                JobStatus.RESOLVING_DATA, JobStatus.FAILED, JobStatus.CANCELLED));
        VALID_TRANSITIONS.put(JobStatus.RESOLVING_DATA, EnumSet.of(
                JobStatus.RENDERING, JobStatus.FAILED, JobStatus.CANCELLED));
        VALID_TRANSITIONS.put(JobStatus.RENDERING, EnumSet.of(
                JobStatus.COMPLETED, JobStatus.FAILED, JobStatus.CANCELLED));
        VALID_TRANSITIONS.put(JobStatus.FAILED, EnumSet.of(
                JobStatus.RESOLVING_DATA,   // retry
                JobStatus.DEAD_LETTER));
        VALID_TRANSITIONS.put(JobStatus.COMPLETED, EnumSet.noneOf(JobStatus.class));
        VALID_TRANSITIONS.put(JobStatus.CANCELLED, EnumSet.noneOf(JobStatus.class));
        VALID_TRANSITIONS.put(JobStatus.DEAD_LETTER, EnumSet.noneOf(JobStatus.class));
    }

    public static boolean isValidTransition(JobStatus from, JobStatus to) {
        Set<JobStatus> allowed = VALID_TRANSITIONS.get(from);
        return allowed != null && allowed.contains(to);
    }
}
