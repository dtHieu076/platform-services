package com.workflowplatform.core.integration.infrastructure.security.apikey;

import com.workflowplatform.core.integration.application.port.out.ApiKeyHashPort;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.domain.valueobject.ServiceStatus;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Class chịu trách nhiệm giải mã, kiểm tra tính hợp lệ của API Key 
 * và trích xuất thông tin dịch vụ tích hợp (Service Actor Principal).
 */
public final class ApiKeyRequestAuthenticationResolver {

    private static final String API_KEY_TYPE = "api_key";

    private final ServiceCredentialRepositoryPort credentials;
    private final ApiKeyHashPort apiKeyHash;
    private final ServiceRepositoryPort services;
    private final ServiceTopicPermissionRepositoryPort permissions;
    private final Clock clock;

    public ApiKeyRequestAuthenticationResolver(
            ServiceCredentialRepositoryPort credentials,
            ApiKeyHashPort apiKeyHash,
            ServiceRepositoryPort services,
            ServiceTopicPermissionRepositoryPort permissions,
            Clock clock
    ) {
        this.credentials = credentials;
        this.apiKeyHash = apiKeyHash;
        this.services = services;
        this.permissions = permissions;
        this.clock = clock;
    }

    /**
     * Xác thực chuỗi API Key thô và chuyển đổi thành đối tượng ActorPrincipal đại diện cho Service.
     */
    public Optional<ActorPrincipal> resolve(String rawApiKey) {

        if (rawApiKey == null || rawApiKey.isBlank()) {
            return Optional.empty();
        }
        String normalizedApiKey = rawApiKey.trim();
        String prefix = apiKeyHash.prefix(normalizedApiKey);

        return credentials
                // Tìm thông tin credential trong CSDL theo tiền tố
                .findByApiKeyPrefix(prefix)
                // Điều kiện 1: Loai credential phải đúng là "api_key"
                .filter(credential -> API_KEY_TYPE.equalsIgnoreCase(
                        credential.credentialType()
                ))
                // Điều kiện 2: Credential vẫn đang trong thời hạn hoạt động (active) tại mốc thời gian hiện tại
                .filter(credential -> credential.activeAt(clock.instant()))
                // Điều kiện 3: Kiểm tra khớp mã băm (Hash) của API Key gửi lên với mã băm lưu trong CSDL
                .filter(credential -> apiKeyHash.matches(
                        normalizedApiKey,
                        credential.apiKeyHash().value()
                ))
                // Bắt đầu truy vấn CSDL để lấy thông tin Service tương ứng
                .flatMap(credential -> services.findById(credential.serviceId()))
                // Điều kiện 4: Service chưa bị xóa mềm (deletedAt == null)
                .filter(service -> service.deletedAt() == null)
                // Điều kiện 5: Service phải đang ở trạng thái ACTIVE
                .filter(service -> service.status() == ServiceStatus.ACTIVE)
                // Đóng gói thông tin Service ID, Environment ID và danh sách Topics được cấp quyền thành ActorPrincipal
                .map(service -> ActorPrincipal.service(
                        service.id().value(),
                        service.environmentId(),
                        grantedTopics(service.id().value())
                ));
    }

    /**
     * Lấy danh sách tên các Topic mà Service này được phép truy cập và chưa bị thu hồi quyền.
     */
    private Set<String> grantedTopics(UUID serviceId) {
        return permissions.list(serviceId)
                .stream()
                // Chỉ lấy các quyền chưa bị thu hồi (revokedAt == null)
                .filter(permission -> permission.revokedAt() == null)
                .map(permission -> permission.topicName())
                // Lọc bỏ các topicName bị null hoặc rỗng
                .filter(name -> name != null && !name.isBlank())
                .map(String::trim)
                // Thu thập thành Tập hợp không thể sửa đổi (Unmodifiable Set)
                .collect(Collectors.toUnmodifiableSet());
    }
}