package com.reportplatform.core.job.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobStatus;

import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SubmitResultResponse(
        UUID jobId, JobChannel channel, JobStatus status, String downloadUrl
) {}
