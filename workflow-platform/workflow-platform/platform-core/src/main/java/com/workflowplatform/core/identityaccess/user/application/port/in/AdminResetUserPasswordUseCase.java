package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.command.AdminResetUserPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordResetView;

/**
 * Inbound Port định nghĩa Use Case Admin thiết lập lại mật khẩu người dùng (UC-UR-12 / US-056).
 */
public interface AdminResetUserPasswordUseCase {

    PasswordResetView execute(AdminResetUserPasswordCommand command);
}
