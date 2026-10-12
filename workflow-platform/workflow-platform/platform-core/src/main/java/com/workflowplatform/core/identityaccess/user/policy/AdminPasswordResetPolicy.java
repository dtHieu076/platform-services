package com.workflowplatform.core.identityaccess.user.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AdminPasswordResetPolicy {

  private static final String PLATFORM_ADMIN_ROLE = "platform_admin";
  private static final String RESET_PRIVILEGE_ROLE = "user.password_reset";
  private static final int MIN_REASON_LENGTH = 10;

  public void validateAdminPrivilege(Set<String> roles) {
    if (roles == null || roles.isEmpty()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED,
          "Bạn không có quyền thực hiện thiết lập lại mật khẩu người dùng");
    }
    boolean authorized =
        roles.stream()
            .anyMatch(
                r ->
                    PLATFORM_ADMIN_ROLE.equalsIgnoreCase(r)
                        || RESET_PRIVILEGE_ROLE.equalsIgnoreCase(r));
    if (!authorized) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED,
          "Chỉ Platform Admin mới được phép thiết lập lại mật khẩu người dùng");
    }
  }

  public void validateNotSelfReset(UUID adminId, UUID targetUserId) {
    Objects.requireNonNull(adminId, "adminId");
    Objects.requireNonNull(targetUserId, "targetUserId");
    if (adminId.equals(targetUserId)) {
      throw BusinessException.of(
          ErrorCode.USE_CHANGE_PASSWORD_INSTEAD,
          "Không được sử dụng chức năng Quản trị để thiết lập lại mật khẩu của chính mình.");
    }
  }

  public void validateHighRiskConfirmation(
      String reason, boolean confirmRisk, String confirmationEmail, String actualTargetEmail) {
    if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED,
          "Lý do thiết lập lại mật khẩu là bắt buộc và phải có độ dài tối thiểu 10 ký tự");
    }
    if (!confirmRisk) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED, "Bắt buộc đánh dấu xác nhận hiểu rõ hậu quả vận hành");
    }
    if (confirmationEmail == null || confirmationEmail.isBlank()) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED,
          "Bắt buộc nhập lại chính xác địa chỉ Email của tài khoản mục tiêu");
    }
    String normalizedConfirmation = confirmationEmail.trim().toLowerCase(Locale.ROOT);
    String normalizedActual =
        actualTargetEmail == null ? "" : actualTargetEmail.trim().toLowerCase(Locale.ROOT);
    if (!normalizedConfirmation.equals(normalizedActual)) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED,
          "Địa chỉ Email đối soát không trùng khớp với tài khoản mục tiêu");
    }
  }
}
