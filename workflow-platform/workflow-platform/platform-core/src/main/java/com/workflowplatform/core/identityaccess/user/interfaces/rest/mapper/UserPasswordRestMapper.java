package com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.user.application.command.AdminResetUserPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.command.ChangeMyPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordChangeView;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordResetView;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.PasswordResetResponse;
import java.util.UUID;

public final class UserPasswordRestMapper {

    public ChangeMyPasswordCommand toCommand(UUID userId, ChangeMyPasswordRequest request, String ip, String userAgent) {
        return new ChangeMyPasswordCommand(
                userId,
                request.currentPassword(),
                request.newPassword(),
                request.confirmPassword(),
                ip,
                userAgent
        );
    }

    public AdminResetUserPasswordCommand toCommand(
            UUID adminId,
            UUID targetUserId,
            AdminResetUserPasswordRequest request,
            String ip,
            String userAgent) {
        return new AdminResetUserPasswordCommand(
                adminId,
                targetUserId,
                request.reason(),
                Boolean.TRUE.equals(request.confirmRisk()),
                request.targetEmailConfirmation(),
                request.forceChangeOnNextLogin() != null && request.forceChangeOnNextLogin(),
                ip,
                userAgent
        );
    }

    public PasswordChangeResponse toResponse(PasswordChangeView view) {
        return new PasswordChangeResponse(
                view.userId(),
                view.changedAt(),
                "Đổi mật khẩu thành công. Các phiên làm việc cũ đã bị thu hồi, vui lòng đăng nhập lại."
        );
    }

    public PasswordResetResponse toResponse(PasswordResetView view) {
        return new PasswordResetResponse(
                view.userId(),
                view.temporaryPassword(),
                view.resetAt(),
                view.mustChangePassword(),
                "CẢNH BÁO: Mật khẩu tạm thời này chỉ hiển thị DUY NHẤT 01 LẦN. Vui lòng sao chép và lưu trữ ngay lập tức."
        );
    }
}
