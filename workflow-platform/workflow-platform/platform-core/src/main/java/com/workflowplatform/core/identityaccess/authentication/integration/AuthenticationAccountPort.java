package com.workflowplatform.core.identityaccess.authentication.integration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Cross-module: đọc/ghi tài khoản xác thực từ module user.
 *
 * <p>Đây là projection nhẹ — không phải entity. Caller không cần biết
 * bảng users có những cột gì.
 */
public interface AuthenticationAccountPort {

  Optional<AccountInfo> findByEmail(String email);

  Optional<AccountInfo> findById(UUID userId);

  /** Tạo tài khoản từ SSO. Không có password nội bộ. */
  UUID createSsoAccount(String email, String displayName);

  void markLogin(UUID userId, Instant now);

  record AccountInfo(
      UUID id,
      String email,
      String displayName,
      String passwordHash,
      String status,
      boolean mustChangePassword,
      Instant deletedAt) {}
}
