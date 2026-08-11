package com.reportplatform.core.reportdefinition.application.command;
import java.util.UUID;
public record AnalyzeDefinitionVersionImpactCommand(UUID definitionId, UUID versionId) {}
