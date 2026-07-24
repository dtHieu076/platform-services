package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

public record RenameReportDefinitionCommand(UUID definitionId, String name, String description) {}
