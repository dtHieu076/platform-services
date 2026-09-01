package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.AdminResetUserPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.AdminResetUserPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.CurrentUserPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHistoryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordResetView;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.domain.policy.AdminPasswordResetPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Instant;
import java.util.Objects;

/**
 * Use Case Handler điều phối nghiệp vụ Admin cưỡng chế thiết lập lại mật khẩu nhân sự khác (US-056 / BR-003).
 */
public final class AdminResetUserPasswordHandler implements AdminResetUserPasswordUseCase {

    private static final int HISTORY_WINDOW_LIMIT = 3;

    private final UserAccountRepositoryPort accounts;
    private final PasswordHashPort passwordHash;
    private final PasswordHistoryRepositoryPort passwordHistory;
    private final CurrentUserPort currentUser;
    private final UserSessionPort sessions;
    private final UserAuditPort audit;
    private final ClockPort clock;
    private final AdminPasswordResetPolicy resetPolicy;

    public AdminResetUserPasswordHandler(
            UserAccountRepositoryPort accounts,
            PasswordHashPort passwordHash,
            PasswordHistoryRepositoryPort passwordHistory,
            CurrentUserPort currentUser,
            UserSessionPort sessions,
            UserAuditPort audit,
            ClockPort clock,
            AdminPasswordResetPolicy resetPolicy) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.passwordHistory = Objects.requireNonNull(passwordHistory, "passwordHistory");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.resetPolicy = Objects.requireNonNull(resetPolicy, "resetPolicy");
    }

    @Override
    public PasswordResetView execute(AdminResetUserPasswordCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();

        // 1. Kiểm tra thẩm quyền Quản trị viên của Actor thực hiện
        resetPolicy.validateAdminPrivilege(currentUser.currentRoles());

        // 2. Chốt chặn cấm Admin tự reset chính mình qua luồng Admin (US-056 S2)
        resetPolicy.validateNotSelfReset(command.adminId(), command.targetUserId());

        // 3. Tải tài khoản người dùng mục tiêu từ CSDL
        UserAccount targetUser = accounts.findById(command.targetUserId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        "Tài khoản người dùng mục tiêu không tồn tại trên hệ thống"));

        if (targetUser.isDisabled()) {
            throw new BusinessException(
                    ErrorCode.USER_NOT_FOUND,
                    "Tài khoản người dùng mục tiêu đã bị vô hiệu hóa hoặc bị xóa mềm");
        }

        // 4. Kiểm tra xác nhận 2 bước cho thao tác rủi ro cao (BR-003)
        resetPolicy.validateHighRiskConfirmation(
                command.reason(),
                command.confirmRisk(),
                command.targetEmailConfirmation(),
                targetUser.email().value());

        // 5. Sinh mật khẩu tạm thời ngẫu nhiên 16 ký tự an toàn (US-056 S1)
        String tempPassword = passwordHash.generateTemporaryPassword();
        String tempPasswordHash = passwordHash.hash(tempPassword);

        // 6. Lưu mật khẩu cũ vào Password History (nếu tài khoản đã có mật khẩu nội bộ trước đó)
        if (targetUser.hasLocalPassword()) {
            passwordHistory.recordPasswordHistory(
                    targetUser.id().value(),
                    targetUser.passwordHash().value(),
                    now);
        }

        // 7. Cập nhật Aggregate: Hash mới + cờ must_change_password theo lựa chọn của Admin (US-056 S3)
        UserAccount updatedTargetUser = targetUser.forcePasswordReset(
                tempPasswordHash,
                command.forceChangeOnNextLogin(),
                now);
        accounts.save(updatedTargetUser);

        // 8. Dọn dẹp bảng lịch sử giữ tối đa 3 bản ghi
        passwordHistory.trimPasswordHistory(targetUser.id().value(), HISTORY_WINDOW_LIMIT);

        // 9. Thu hồi toàn bộ phiên làm việc cũ của tài khoản mục tiêu (US-057 S2/S3)
        sessions.invalidateAllSessions(targetUser.id().value());

        // 10. Ghi Audit Log user.password_reset (BR-004 / BR-005 - Tuyệt đối không log mật khẩu tạm)
        audit.userPasswordReset(
                command.adminId(),
                targetUser.id().value(),
                command.reason(),
                command.ipAddress(),
                command.userAgent());

        // 11. Trả về kết quả chứa tempPassword trong duy nhất phản hồi này (Show-once)
        return new PasswordResetView(
                targetUser.id().value(),
                tempPassword,
                now,
                command.forceChangeOnNextLogin());
    }
}
