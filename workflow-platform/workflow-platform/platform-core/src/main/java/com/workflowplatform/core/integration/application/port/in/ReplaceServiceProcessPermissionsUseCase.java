package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.ReplaceServiceProcessPermissionsCommand;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;

public interface ReplaceServiceProcessPermissionsUseCase {
    List<ServiceProcessPermissionView> execute(ReplaceServiceProcessPermissionsCommand command);
}
