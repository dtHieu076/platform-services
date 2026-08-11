package com.reportplatform.core.reportdefinition.application.command;

import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import java.util.UUID;

/** US-011 S5: bật/tắt Report Definition. */
public record ChangeDefinitionStatusCommand(UUID definitionId, DefinitionStatus newStatus) {
    public ChangeDefinitionStatusCommand {
        if (newStatus == null) throw new IllegalArgumentException("newStatus must not be null");
    }
}
