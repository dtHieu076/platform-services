package com.reportplatform.core.reportdefinition.application.command;

import java.util.UUID;

/** US-012 S3: đánh dấu 1 field deprecated trên DRAFT version. */
public record DeprecateFieldCommand(UUID definitionId, UUID versionId, String fieldName) {
    public DeprecateFieldCommand {
        if (fieldName == null || fieldName.isBlank())
            throw new IllegalArgumentException("fieldName must not be blank");
    }
}
