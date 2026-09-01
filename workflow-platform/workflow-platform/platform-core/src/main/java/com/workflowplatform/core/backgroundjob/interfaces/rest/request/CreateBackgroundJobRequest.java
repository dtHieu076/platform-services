package com.workflowplatform.core.backgroundjob.interfaces.rest.request;

import java.util.Map;

public record CreateBackgroundJobRequest(String jobType, Map<String,Object> payload) {}
