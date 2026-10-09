package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.port.out.ApiKeyHashPort;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.SecretStorePort;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.domain.model.ServiceCredential;
import com.workflowplatform.core.integration.domain.policy.ServiceCredentialPolicy;
import com.workflowplatform.core.integration.domain.valueobject.ServiceStatus;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
@Transactional
@RequiredArgsConstructor
public class GenerateServiceCredentialHandler implements GenerateServiceCredentialUseCase {

  private static final int DEFAULT_EXPIRES_IN_DAYS = 90;
  private static final int MAX_EXPIRES_IN_DAYS = 3650;
  private static final String SHOW_ONCE_WARNING =
      "Mật khẩu tạm thời này chỉ hiển thị DUY NHẤT 01 LẦN. "
          + "Vui lòng sao chép và lưu trữ ngay lập tức.";

  private final ServiceRepositoryPort services;
  private final ServiceCredentialRepositoryPort credentials;
  private final EnvironmentResolverPort environments;
  private final ApiKeyHashPort apiKeys;
  private final SecretStorePort secretStore;
  private final ServiceCredentialPolicy policy;
  private final ClockPort clock;

  @Override
  public CredentialCreatedView execute(GenerateServiceCredentialCommand command) {
    Objects.requireNonNull(command, "command");

    Instant now = clock.now();
    UUID environmentId = environments.resolve(command.environment());

    // 1. Tải Service mục tiêu — chặn nếu không tồn tại hoặc đã soft-delete.
    Service service =
        services
            .findByIdAndEnvironment(command.serviceId(), environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.SERVICE_NOT_FOUND,
                        "Service không tồn tại trong environment hiện tại"));

    if (service.deletedAt() != null || service.status() == ServiceStatus.DELETED) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Service đã bị xóa và không thể cấp credential");
    }

    // 2. Validate expiresInDays theo policy.
    policy.validateExpiresInDays(command.expiresInDays(), MAX_EXPIRES_IN_DAYS);

    // 3. Tính expiresAt.
    int days = command.expiresInDays() == null ? DEFAULT_EXPIRES_IN_DAYS : command.expiresInDays();
    Instant expiresAt = now.plus(Duration.ofDays(days));

    // 4. Xác định số credential đang active TRƯỚC khi revoke.
    List<ServiceCredential> existing = credentials.findByServiceId(command.serviceId());
    long activeBefore = existing.stream().filter(c -> c.activeAt(now)).count();

    // 5. Thu hồi credential cũ nếu được yêu cầu.
    if (command.revokeExisting()) {
      credentials.revokeActiveByServiceId(command.serviceId(), command.actorId());
    }

    // 6. Sinh secret material.
    String rawSecret = apiKeys.generateRawSecret();
    String prefix = apiKeys.prefix(rawSecret);

    // 7. Bảo vệ secret qua Secret Store và nhận reference opaque.
    String secretReference = secretStore.store(rawSecret);

    // 8. Tạo credential aggregate và lưu.
    ServiceCredential credential =
        ServiceCredential.issueApiKey(
            command.serviceId(),
            command.label(),
            prefix,
            secretReference,
            expiresAt,
            command.actorId(),
            now);
    ServiceCredential saved = credentials.save(credential);

    // 9. Chuyển Service từ inactive sang active nếu đây là credential hoạt động đầu tiên.
    Service finalService = service;
    if (activeBefore == 0 && service.status() == ServiceStatus.INACTIVE) {
      finalService = services.save(service.activate(now));
    }

    // 10. Trả kết quả — secret chỉ xuất hiện trong response này (show-once).
    return new CredentialCreatedView(
        saved.id().value(),
        saved.serviceId(),
        saved.credentialType(),
        rawSecret,
        saved.apiKeyPrefix().value(),
        saved.issuedAt(),
        saved.expiresAt(),
        saved.status(),
        finalService.status().dbValue(),
        SHOW_ONCE_WARNING);
  }
}
