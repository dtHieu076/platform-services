package com.reportplatform.core.job.interfaces.rest.dto.request;

import jakarta.validation.constraints.Size;

public record CancelJobRequest(@Size(max = 500) String reason) {}
