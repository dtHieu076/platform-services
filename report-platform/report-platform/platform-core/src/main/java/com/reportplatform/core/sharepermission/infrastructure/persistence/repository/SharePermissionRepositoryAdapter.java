package com.reportplatform.core.sharepermission.infrastructure.persistence.repository;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;
import com.reportplatform.core.sharepermission.infrastructure.persistence.mapper.SharePermissionJpaMapper;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class SharePermissionRepositoryAdapter implements SharePermissionRepository {

    private final SharePermissionSpringDataRepository springData;

    public SharePermissionRepositoryAdapter(SharePermissionSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override
    public Optional<SharePermission> findById(SharePermissionId id) {
        return springData.findById(id.value()).map(SharePermissionJpaMapper::toDomain);
    }

    @Override
    public Optional<SharePermission> findActive(TenantId grantee, UUID definitionId) {
        return springData.findByGranteeTenantIdAndDefinitionIdAndStatus(
                grantee.value(), definitionId, PermissionStatus.ACTIVE.name())
                .map(SharePermissionJpaMapper::toDomain);
    }

    @Override
    public SharePermission save(SharePermission p) {
        return SharePermissionJpaMapper.toDomain(
                springData.save(SharePermissionJpaMapper.toJpa(p)));
    }
}
