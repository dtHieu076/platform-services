package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

/** US-012 S8. force=true cưỡng chế xóa (bắt buộc reason). */
public record DeleteVersionCommand(UUID definitionId, UUID versionId, boolean force, String reason) {}
