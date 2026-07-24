package com.reportplatform.core.job.application.view;

import com.reportplatform.core.job.domain.model.JobStatus;

import java.time.Instant;

public record StatusHistoryView(JobStatus fromStatus, JobStatus toStatus, String note, Instant changedAt) {}
