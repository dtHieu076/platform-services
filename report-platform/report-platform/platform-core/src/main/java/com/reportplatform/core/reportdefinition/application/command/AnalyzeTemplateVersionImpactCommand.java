package com.reportplatform.core.reportdefinition.application.command;
import java.util.UUID;
public record AnalyzeTemplateVersionImpactCommand(UUID templateId, int versionNumber) {
    public AnalyzeTemplateVersionImpactCommand {
        if (versionNumber < 1) throw new IllegalArgumentException("versionNumber >= 1");
    }
}
