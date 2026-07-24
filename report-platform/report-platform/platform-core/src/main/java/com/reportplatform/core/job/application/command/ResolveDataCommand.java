package com.reportplatform.core.job.application.command;

import java.util.UUID;

/** Bước resolve data: claim incoming data theo correlationId của job. */
public record ResolveDataCommand(UUID jobId) {}
