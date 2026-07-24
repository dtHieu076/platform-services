package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.command.RevokeSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

public interface RevokeSharePermissionUseCase {
    SharePermissionView execute(RevokeSharePermissionCommand command);
}
