package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;
import java.util.Optional;

/**
 * @deprecated Use SaveGlobalConfigGroupUseCase and GetGlobalSystemConfigValueUseCase.
 * This compatibility port is kept temporarily for existing SSO/authentication callers.
 */
@Deprecated
public interface GlobalSystemConfigUseCase {
    void saveGroup(SaveGlobalConfigGroupCommand command);
    Optional<String> getValue(String configKey);
}
