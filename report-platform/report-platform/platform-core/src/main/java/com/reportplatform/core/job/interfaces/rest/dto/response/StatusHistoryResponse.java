package com.reportplatform.core.job.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.domain.model.JobStatus;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record StatusHistoryResponse(JobStatus fromStatus, JobStatus toStatus, String note, Instant changedAt) {}
