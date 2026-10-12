package com.workflowplatform.core.identityaccess.bootstrap.dto.request;

import java.util.Objects;

/**
 * Input cho Use Case bootstrap admin.
 *
 * <p>Không dùng Jakarta Validation vì đây là internal contract — được gọi
 * từ {@link com.workflowplatform.core.identityaccess.bootstrap.AdminInitializer}
 * đọc giá trị từ {@code @Value}. Validation phải tự thực hiện tại record
 * constructor vì không có {@code @Valid} trigger.
 */
public record BootstrapAdministratorRequest(
    String email, String configuredPassword, String displayName) {

  public BootstrapAdministratorRequest {
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(configuredPassword, "configuredPassword");
    Objects.requireNonNull(displayName, "displayName");

    if (email.isBlank()) {
      throw new IllegalArgumentException("email must not be blank");
    }
    if (configuredPassword.isBlank()) {
      throw new IllegalArgumentException("configuredPassword must not be blank");
    }
    if (displayName.isBlank()) {
      throw new IllegalArgumentException("displayName must not be blank");
    }
  }

  @Override
  public String toString() {
    return "BootstrapAdministratorRequest["
        + "email=" + email
        + ", configuredPassword=[REDACTED]"
        + ", displayName=" + displayName
        + ']';
  }
}
