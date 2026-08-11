package com.reportplatform.core.reportdefinition.application.command;
import java.util.UUID;
public record AnalyzeFieldImpactCommand(UUID definitionId, UUID versionId, String fieldName) {
    public AnalyzeFieldImpactCommand {
        if (fieldName == null || fieldName.isBlank())
            throw new IllegalArgumentException("fieldName must not be blank");
    }
}
