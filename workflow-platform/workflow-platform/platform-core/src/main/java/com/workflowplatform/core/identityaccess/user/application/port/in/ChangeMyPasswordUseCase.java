package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.command.ChangeMyPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordChangeView;

/**
 * Inbound Port định nghĩa Use Case tự đổi mật khẩu cá nhân (UC-UR-12 / US-055).
 */
public interface ChangeMyPasswordUseCase {

    PasswordChangeView execute(ChangeMyPasswordCommand command);
}
