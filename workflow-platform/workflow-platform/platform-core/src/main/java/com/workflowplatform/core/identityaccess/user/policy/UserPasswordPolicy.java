package com.workflowplatform.core.identityaccess.user.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class UserPasswordPolicy {

  private static final int MIN_LENGTH = 8;
  private static final Pattern HAS_UPPERCASE = Pattern.compile(".*[A-Z].*");
  private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");
  private static final Pattern HAS_SPECIAL =
      Pattern.compile(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*");

  public void validatePasswordPolicy(String password) {
    if (password == null || password.isBlank()) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu không được để trống");
    }
    if (password.length() < MIN_LENGTH) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải có độ dài tối thiểu 8 ký tự");
    }
    if (!HAS_UPPERCASE.matcher(password).matches()) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 chữ cái viết hoa");
    }
    if (!HAS_DIGIT.matcher(password).matches()) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 chữ số");
    }
    if (!HAS_SPECIAL.matcher(password).matches()) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 ký tự đặc biệt");
    }
  }

  public void validateConfirmation(String newPassword, String confirmPassword) {
    Objects.requireNonNull(newPassword, "newPassword");
    if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_CONFIRMATION_MISMATCH,
          "Mật khẩu xác nhận không trùng khớp với mật khẩu mới");
    }
  }

  public void validateNotReused(boolean matchesCurrent, boolean matchesAnyRecentHistory) {
    if (matchesCurrent || matchesAnyRecentHistory) {
      throw BusinessException.of(
          ErrorCode.PASSWORD_HISTORY_VIOLATION,
          "Không được sử dụng lại mật khẩu hiện tại hoặc 3 mật khẩu gần nhất");
    }
  }

  public void validateHasLocalPassword(boolean hasLocalPassword) {
    if (!hasLocalPassword) {
      throw BusinessException.of(
          ErrorCode.NO_LOCAL_PASSWORD,
          "Tài khoản định danh qua SSO, vui lòng đổi mật khẩu tại nhà cung cấp định danh doanh"
              + " nghiệp");
    }
  }

  public void validateCurrentPasswordMatches(boolean matches) {
    if (!matches) {
      throw BusinessException.of(
          ErrorCode.CURRENT_PASSWORD_MISMATCH, "Mật khẩu hiện tại không chính xác");
    }
  }
}
