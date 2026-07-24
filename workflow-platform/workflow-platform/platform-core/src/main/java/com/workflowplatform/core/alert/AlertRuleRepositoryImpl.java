package com.workflowplatform.core.alert;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Default implementation of {@link AlertRuleRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class AlertRuleRepositoryImpl implements AlertRuleRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<AlertRuleEntity> searchByEnvironmentAndScope(UUID environmentId, Set<UUID> scopeTeamIds, Pageable pageable) {
        // Step 1: build the base JPQL, optionally restricted to the caller's owning teams
        String baseJpql = "FROM AlertRuleEntity a WHERE a.environmentId = :environmentId" +
                (scopeTeamIds != null ? " AND a.ownerTeamId IN :scopeTeamIds" : "");

        TypedQuery<AlertRuleEntity> query = entityManager.createQuery("SELECT a " + baseJpql, AlertRuleEntity.class)
                .setParameter("environmentId", environmentId);
        TypedQuery<Long> countQuery = entityManager.createQuery("SELECT COUNT(a) " + baseJpql, Long.class)
                .setParameter("environmentId", environmentId);
        if (scopeTeamIds != null) {
            query.setParameter("scopeTeamIds", scopeTeamIds);
            countQuery.setParameter("scopeTeamIds", scopeTeamIds);
        }
        query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());

        // Step 2: wrap into a Spring Data Page
        List<AlertRuleEntity> content = query.getResultList();
        long total = countQuery.getSingleResult();
        return new PageImpl<>(content, pageable, total);
    }
}
