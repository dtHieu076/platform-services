package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.DeleteVersionCommand;

public interface DeleteVersionUseCase {
    void execute(DeleteVersionCommand command);
}
