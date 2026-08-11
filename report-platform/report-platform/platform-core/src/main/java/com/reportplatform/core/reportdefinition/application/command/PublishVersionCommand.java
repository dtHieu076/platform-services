package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

/** US-042 S3: confirmExtraFields=true xác nhận publish khi schema còn field thừa (soft mode). */
public record PublishVersionCommand(UUID definitionId, UUID versionId, boolean confirmExtraFields) {}
