package com.reportplatform.core.job.application.command;

import java.util.UUID;

/** Async consumer (Kafka listener) gọi để xử lý job đã submit theo kênh ASYNC. */
public record ProcessJobCommand(UUID jobId) {}
