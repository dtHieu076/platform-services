package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

public record ArchiveVersionCommand(UUID definitionId, UUID versionId) {}
