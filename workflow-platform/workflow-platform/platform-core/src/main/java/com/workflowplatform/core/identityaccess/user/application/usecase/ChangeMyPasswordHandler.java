package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.ChangeMyPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.ChangeMyPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHistoryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordChangeView;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserPasswordPolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Use Case Handler điều phối toàn bộ nghiệp vụ tự đổi mật khẩu cá nhân (Self-Service - UC-UR-12 / US-055).
 */
public final class ChangeMyPasswordHandler implements ChangeMyPasswordUseCase {

    private static final int HISTORY_WINDOW_LIMIT = 3;

    private final UserAccountRepositoryPort accounts;
    private final PasswordHashPort passwordHash;
    private final PasswordHistoryRepositoryPort passwordHistory;
    private final UserSessionPort sessions;
    private final UserAuditPort audit;
    private final ClockPort clock;
    private final UserPasswordPolicy policy;

    public ChangeMyPasswordHandler(
            UserAccountRepositoryPort accounts,
            PasswordHashPort passwordHash,
            PasswordHistoryRepositoryPort passwordHistory,
            UserSessionPort sessions,
            UserAuditPort audit,
            ClockPort clock,
            UserPasswordPolicy policy) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.passwordHistory = Objects.requireNonNull(passwordHistory, "passwordHistory");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    @Override
    public PasswordChangeView execute(ChangeMyPasswordCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();

        // 1. Tải tài khoản người dùng từ CSDL và kiểm tra tính khả dụng
        UserAccount user = accounts.findById(command.userId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND,
                        "Tài khoản người dùng không tồn tại trên hệ thống"));

        if (user.isDisabled()) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Tài khoản người dùng đã bị vô hiệu hóa hoặc không còn khả dụng trên hệ thống");
        }

        // 2. Chặn đổi mật khẩu nếu tài khoản SSO không có mật khẩu nội bộ (US-055 S5)
        policy.validateHasLocalPassword(user.hasLocalPassword());

        // 3. Xác thực mật khẩu hiện tại do Actor cung cấp (US-055 S2)
        boolean currentMatches = passwordHash.matches(
                command.currentPassword(),
                user.passwordHash().value());
        policy.validateCurrentPasswordMatches(currentMatches);

        // 4. Đối soát mật khẩu mới và mật khẩu xác nhận phải trùng khớp
        policy.validateConfirmation(command.newPassword(), command.confirmPassword());

        // 5. Kiểm tra Password Policy (>= 8 ký tự, 1 hoa, 1 số, 1 ký tự đặc biệt - US-055 S3)
        policy.validatePasswordPolicy(command.newPassword());

        // 6. Lấy 3 mật khẩu băm gần nhất và đối soát chống tái sử dụng (US-055 S4)
        List<String> recentHashes = passwordHistory.findRecentPasswordHashes(
                user.id().value(),
                HISTORY_WINDOW_LIMIT);

        boolean matchesCurrent = passwordHash.matches(command.newPassword(), user.passwordHash().value());
        boolean matchesRecent = recentHashes.stream()
                .anyMatch(hash -> passwordHash.matches(command.newPassword(), hash));

        policy.validateNotReused(matchesCurrent, matchesRecent);

        // 7. Lưu hash của mật khẩu hiện hành vào bảng lịch sử trước khi thay thế
        passwordHistory.recordPasswordHistory(
                user.id().value(),
                user.passwordHash().value(),
                now);

        // 8. Băm mật khẩu mới Bcrypt và cập nhật Aggregate Root
        String newPasswordHash = passwordHash.hash(command.newPassword());
        UserAccount updatedUser = user.changePasswordHash(newPasswordHash, now);
        accounts.save(updatedUser);

        // 9. Dọn dẹp bảng lịch sử chỉ giữ tối đa 3 bản ghi bị thay thế gần nhất
        passwordHistory.trimPasswordHistory(user.id().value(), HISTORY_WINDOW_LIMIT);

        // 10. Thu hồi tức thời toàn bộ phiên làm việc cũ (US-057 S2/S3)
        sessions.invalidateAllSessions(user.id().value());

        // 11. Ghi nhận nhật ký kiểm toán bất biến user.password_change_self (BR-004 / BR-005)
        audit.userPasswordChanged(user.id().value(), command.ipAddress(), command.userAgent());

        return new PasswordChangeView(user.id().value(), now, true);
    }
}
