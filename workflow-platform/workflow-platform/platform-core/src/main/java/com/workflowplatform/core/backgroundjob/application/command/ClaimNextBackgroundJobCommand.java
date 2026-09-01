package com.workflowplatform.core.backgroundjob.application.command;

public record ClaimNextBackgroundJobCommand(com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType jobType) {}
