package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Objects;

/*
 * Value Object đại diện cho tham chiếu opaque tới secret đã được Secret Store bảo vệ.
 */
public record SecretReference(String value) {

  public SecretReference {
    // Step 1: Validate null
    Objects.requireNonNull(value, "SecretReference value cannot be null");

    // Step 2: Trim whitespace
    value = value.trim();

    // Step 3: Validate isBlank
    if (value.isBlank()) {
        throw new IllegalArgumentException("SecretReference value cannot be blank");
    }

    // Step 4: Validate length <= 64
    if (value.length() > 64) {
        throw new IllegalArgumentException("SecretReference value cannot exceed 64 characters");
    }
  }

  public static SecretReference of(String value) {
    return new SecretReference(value);
  }
}
