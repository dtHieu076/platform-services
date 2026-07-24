package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

public record PublishVersionCommand(UUID definitionId, UUID versionId) {}
