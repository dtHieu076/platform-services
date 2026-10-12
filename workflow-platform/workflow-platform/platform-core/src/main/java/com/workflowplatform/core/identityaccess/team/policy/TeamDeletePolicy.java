package com.workflowplatform.core.identityaccess.team.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TeamDeletePolicy {

  private static final int MIN_REASON_LENGTH = 10;

  public void validateOrphanGuard(
      boolean ownsActiveProcess, boolean ownsActiveService, boolean ownsActiveTopic) {
    if (ownsActiveProcess || ownsActiveService || ownsActiveTopic) {
      throw BusinessException.of(
          ErrorCode.OWNER_TEAM_ORPHAN_RISK,
          "Không thể chấm dứt vòng đời Team: Team vẫn còn sở hữu "
              + "các Process Definition, Service hoặc Topic đang hoạt động.");
    }
  }

  public void validateHighRiskConfirmation(
      String reason, boolean confirmRisk, String confirmationSlug, String actualSlug) {

    if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
          "Lý do xóa Team là bắt buộc và phải có độ dài tối thiểu "
              + MIN_REASON_LENGTH
              + " ký tự.");
    }

    if (!confirmRisk) {
      throw BusinessException.of(
          ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
          "Bắt buộc đánh dấu xác nhận đã hiểu rõ hậu quả thao tác trước khi xóa Team.");
    }

    if (confirmationSlug == null || confirmationSlug.isBlank()) {
      throw BusinessException.of(
          ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
          "Bắt buộc nhập lại mã slug của Team để đối soát xác nhận xóa.");
    }

    String normalizedConfirmation = confirmationSlug.trim().toLowerCase(Locale.ROOT);
    String normalizedActual = actualSlug == null ? "" : actualSlug.trim().toLowerCase(Locale.ROOT);

    if (!normalizedConfirmation.equals(normalizedActual)) {
      throw BusinessException.of(
          ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
          "Mã slug đối soát không trùng khớp với Team mục tiêu.");
    }
  }
}
