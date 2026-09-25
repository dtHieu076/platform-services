package com.workflowplatform.core.integration.infrastructure.processdefinition;

import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.domain.valueobject.ServiceStatus;
import com.workflowplatform.core.processdefinition.application.port.out.ServiceTopicGrantPort;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class ProcessDefinitionServiceTopicGrantAdapter implements ServiceTopicGrantPort {

    private static final Set<ServiceStatus> ASSIGNABLE_STATUSES =
            Set.of(ServiceStatus.ACTIVE, ServiceStatus.INACTIVE);

    private final ServiceRepositoryPort services;
    private final ServiceTopicPermissionRepositoryPort permissions;

    public ProcessDefinitionServiceTopicGrantAdapter(
            ServiceRepositoryPort services,
            ServiceTopicPermissionRepositoryPort permissions
    ) {
        this.services = Objects.requireNonNull(services, "services");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    @Override
    public void grantAll(UUID environmentId, List<ServiceTopicGrant> grants, UUID actorId) {
        Objects.requireNonNull(environmentId, "environmentId is required");
        Objects.requireNonNull(actorId, "actorId is required");

        List<ServiceTopicGrant> safeGrants =
                grants == null ? List.of() : List.copyOf(grants);

        validateNoDuplicateGrants(safeGrants);

        for (ServiceTopicGrant grant : safeGrants) {
            Service service = services
                    .findByIdAndEnvironment(grant.serviceId(), environmentId)
                    .orElseThrow(() -> BusinessException.of(
                            ErrorCode.VALIDATION_ERROR,
                            "Service không tồn tại trong environment: " + grant.serviceId()
                    ));

            validateAssignableService(service);

            permissions.grant(
                    grant.serviceId(),
                    grant.topicId(),
                    grant.topicName(),
                    actorId
            );
        }
    }

    private void validateAssignableService(Service service) {
        ServiceStatus status = service.status();

        if (!ASSIGNABLE_STATUSES.contains(status)) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Service không được phép nhận Topic khi có trạng thái "
                            + status.dbValue() + ": " + service.id().value()
            );
        }

        if (service.deletedAt() != null) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Service đã bị xóa và không thể được gán Topic: " + service.id().value()
            );
        }
    }

    private void validateNoDuplicateGrants(List<ServiceTopicGrant> grants) {
        Set<ServiceTopicGrantKey> seen = new HashSet<>();

        for (ServiceTopicGrant grant : grants) {
            Objects.requireNonNull(grant, "grant must not be null");

            ServiceTopicGrantKey key =
                    new ServiceTopicGrantKey(grant.serviceId(), grant.topicId());

            if (!seen.add(key)) {
                throw BusinessException.of(
                        ErrorCode.VALIDATION_ERROR,
                        "Duplicate Service-Topic grant: serviceId=" + grant.serviceId()
                                + ", topicId=" + grant.topicId()
                );
            }
        }
    }

    private record ServiceTopicGrantKey(UUID serviceId, UUID topicId) {
    }
}