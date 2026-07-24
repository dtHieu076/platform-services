package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.command.UpdateAdminStatusCommand;
import com.reportplatform.core.admin.application.view.AdminView;

public interface UpdateAdminStatusUseCase {
    AdminView execute(UpdateAdminStatusCommand command);
}
