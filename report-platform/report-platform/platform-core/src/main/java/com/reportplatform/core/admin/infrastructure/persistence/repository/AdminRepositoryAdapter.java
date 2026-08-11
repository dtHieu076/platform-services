package com.reportplatform.core.admin.infrastructure.persistence.repository;

import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.admin.infrastructure.persistence.mapper.AdminJpaMapper;

import java.util.Objects;
import java.util.Optional;

public final class AdminRepositoryAdapter implements AdminRepository {

    private final AdminSpringDataRepository springData;

    public AdminRepositoryAdapter(AdminSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData);
    }

    @Override public Optional<Admin> findById(AdminId id) {
        return springData.findById(id.value()).map(AdminJpaMapper::toDomain);
    }
    @Override public Optional<Admin> findByUsername(Username u) {
        return springData.findByUsername(u.value()).map(AdminJpaMapper::toDomain);
    }
    @Override public boolean existsByUsername(Username u) {
        return springData.existsByUsername(u.value());
    }
    @Override public Admin save(Admin a) {
        return AdminJpaMapper.toDomain(springData.save(AdminJpaMapper.toJpa(a)));
    }
    @Override public long countActiveByRole(AdminRole role) {
        return springData.countByRoleAndStatus(role.name(), AdminStatus.ACTIVE.name());
    }
}
