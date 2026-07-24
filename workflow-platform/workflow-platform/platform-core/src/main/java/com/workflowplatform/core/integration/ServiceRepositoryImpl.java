package com.workflowplatform.core.integration;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import com.workflowplatform.core.integration.dto.ServiceLookupResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Default implementation of {@link ServiceRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class ServiceRepositoryImpl implements ServiceRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<ServiceEntity> searchServices(UUID environmentId, String status, UUID ownerTeamId,
            Set<UUID> scopeTeamIds, Pageable pageable) {
        // Step 1: build the dynamic filter JPQL
        StringBuilder jpql = new StringBuilder(
                "SELECT s FROM ServiceEntity s WHERE s.environmentId = :environmentId AND s.deletedAt IS NULL");
        StringBuilder countJpql = new StringBuilder(
                "SELECT COUNT(s) FROM ServiceEntity s WHERE s.environmentId = :environmentId AND s.deletedAt IS NULL");
        if (scopeTeamIds != null) {
            jpql.append(" AND s.ownerTeamId IN :scopeTeamIds");
            countJpql.append(" AND s.ownerTeamId IN :scopeTeamIds");
        }
        if (status != null) {
            jpql.append(" AND s.status = :status");
            countJpql.append(" AND s.status = :status");
        }
        if (ownerTeamId != null) {
            jpql.append(" AND s.ownerTeamId = :ownerTeamId");
            countJpql.append(" AND s.ownerTeamId = :ownerTeamId");
        }

        // Step 2: execute content + count queries with the same parameter set
        TypedQuery<ServiceEntity> query = entityManager.createQuery(jpql.toString(), ServiceEntity.class);
        TypedQuery<Long> countQuery = entityManager.createQuery(countJpql.toString(), Long.class);
        query.setParameter("environmentId", environmentId);
        countQuery.setParameter("environmentId", environmentId);
        if (scopeTeamIds != null) {
            query.setParameter("scopeTeamIds", scopeTeamIds);
            countQuery.setParameter("scopeTeamIds", scopeTeamIds);
        }
        if (status != null) {
            query.setParameter("status", status);
            countQuery.setParameter("status", status);
        }
        if (ownerTeamId != null) {
            query.setParameter("ownerTeamId", ownerTeamId);
            countQuery.setParameter("ownerTeamId", ownerTeamId);
        }
        query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());

        List<ServiceEntity> content = query.getResultList();
        long total = countQuery.getSingleResult();
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public List<ServiceLookupResponse> lookupActiveServices(UUID environmentId, Set<UUID> scopeTeamIds, int limit) {
        StringBuilder jpql = new StringBuilder(
                "SELECT s.id, s.name, s.displayName FROM ServiceEntity s " +
                        "WHERE s.environmentId = :envId AND s.status = 'active' AND s.deletedAt IS NULL");

        if (scopeTeamIds != null) {
            jpql.append(" AND s.ownerTeamId IN :scopeTeamIds");
        }
        jpql.append(" ORDER BY s.displayName ASC");

        var query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("envId", environmentId);

        if (scopeTeamIds != null) {
            query.setParameter("scopeTeamIds", scopeTeamIds.isEmpty() ? List.of(UUID.randomUUID()) : scopeTeamIds);
        }

        query.setMaxResults(limit);

        List<Object[]> rows = query.getResultList();
        List<ServiceLookupResponse> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new ServiceLookupResponse(
                    (UUID) row[0],
                    (String) row[1],
                    (String) row[2]));
        }
        return result;
    }
}
