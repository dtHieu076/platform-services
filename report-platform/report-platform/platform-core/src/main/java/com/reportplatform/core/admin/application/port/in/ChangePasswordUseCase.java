package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.command.ChangePasswordCommand;

public interface ChangePasswordUseCase {
    void execute(ChangePasswordCommand command);
}
