package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.ReplaceServiceTopicPermissionsCommand;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;

public interface ReplaceServiceTopicPermissionsUseCase {
    List<ServiceTopicPermissionView> execute(ReplaceServiceTopicPermissionsCommand command);
}
