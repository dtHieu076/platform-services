package com.reportplatform.core.job.application.command;

import java.util.UUID;

/** Bước render: dùng data đã resolve + template → sinh file output → lưu result. */
public record RenderJobCommand(UUID jobId) {}
