package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.command.GrantSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

public interface GrantSharePermissionUseCase {
    SharePermissionView execute(GrantSharePermissionCommand command);
}
