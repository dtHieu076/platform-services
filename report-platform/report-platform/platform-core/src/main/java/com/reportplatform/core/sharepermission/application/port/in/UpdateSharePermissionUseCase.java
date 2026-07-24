package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.command.UpdateSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

public interface UpdateSharePermissionUseCase {
    SharePermissionView execute(UpdateSharePermissionCommand command);
}
