package com.reportplatform.core.job.application.command;

import java.util.UUID;

public record CancelJobCommand(UUID jobId, String reason) {}
