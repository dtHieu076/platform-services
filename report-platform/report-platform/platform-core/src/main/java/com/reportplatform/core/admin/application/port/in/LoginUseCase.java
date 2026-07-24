package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.command.LoginCommand;
import com.reportplatform.core.admin.application.view.LoginResultView;

public interface LoginUseCase {
    LoginResultView execute(LoginCommand command);
}
