package com.workflow_platform.core.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceCredentialRepository extends JpaRepository<ServiceCredentialEntity, UUID> {
    Optional<ServiceCredentialEntity> findByClientId(String clientId);
    List<ServiceCredentialEntity> findByServiceIdAndStatus(UUID serviceId, String status);
}
