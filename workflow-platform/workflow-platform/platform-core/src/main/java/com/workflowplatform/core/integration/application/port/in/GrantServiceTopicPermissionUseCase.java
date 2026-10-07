package com.workflowplatform.core.integration.application.port.in;
import com.workflowplatform.core.integration.application.command.GrantServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
public interface GrantServiceTopicPermissionUseCase { ServiceTopicPermissionView execute(GrantServiceTopicPermissionCommand command); }
