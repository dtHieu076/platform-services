package com.workflowplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ServiceTopicPermissionRepository extends JpaRepository<ServiceTopicPermissionEntity, UUID>,
        ServiceTopicPermissionRepositoryCustom {

    @Query("SELECT p.topicId FROM ServiceTopicPermissionEntity p WHERE p.serviceId = :serviceId AND p.revokedAt IS NULL")
    List<UUID> findActiveTopicIdsByServiceId(@Param("serviceId") UUID serviceId);

    // Đếm service có quyền xử lý cho từng topic (batch, chống N+1)
    @Query("SELECT p.topicId, COUNT(DISTINCT p.serviceId) " +
            "FROM ServiceTopicPermissionEntity p " +
            "JOIN ServiceEntity s ON s.id = p.serviceId " +
            "WHERE p.topicId IN :topicIds " +
            "  AND p.revokedAt IS NULL " +
            "  AND s.deletedAt IS NULL " +
            "GROUP BY p.topicId")
    List<Object[]> countActiveServicesByTopicIds(@Param("topicIds") Collection<UUID> topicIds);

    // Đếm service đang online cho từng topic
    @Query("SELECT p.topicId, COUNT(DISTINCT p.serviceId) " +
            "FROM ServiceTopicPermissionEntity p " +
            "JOIN ServiceEntity s ON s.id = p.serviceId " +
            "WHERE p.topicId IN :topicIds " +
            "  AND p.revokedAt IS NULL " +
            "  AND s.deletedAt IS NULL " +
            "  AND s.connectionStatus = 'online' " +
            "GROUP BY p.topicId")
    List<Object[]> countOnlineServicesByTopicIds(@Param("topicIds") Collection<UUID> topicIds);
}