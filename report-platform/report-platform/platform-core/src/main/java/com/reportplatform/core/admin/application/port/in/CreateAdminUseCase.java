package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.command.CreateAdminCommand;
import com.reportplatform.core.admin.application.view.AdminView;

public interface CreateAdminUseCase {
    AdminView execute(CreateAdminCommand command);
}
