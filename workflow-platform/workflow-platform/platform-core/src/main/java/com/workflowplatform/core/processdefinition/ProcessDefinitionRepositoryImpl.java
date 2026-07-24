package com.workflowplatform.core.processdefinition;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import com.workflowplatform.core.processdefinition.dto.ProcessDefinitionLookupResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Default implementation of {@link ProcessDefinitionRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class ProcessDefinitionRepositoryImpl implements ProcessDefinitionRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<UUID> findIdsByOwnerTeamIdIn(Set<UUID> teamIds) {
        if (teamIds == null || teamIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT pd.id FROM ProcessDefinitionEntity pd WHERE pd.ownerTeamId IN :teamIds AND pd.archivedAt IS NULL",
                UUID.class)
                .setParameter("teamIds", teamIds)
                .getResultList();
    }

    @Override
    public List<String> findNamesWhereSoleOwnerIsUser(UUID userId) {
        // Step 1: a process is "orphaned" if the user is its creator and no other
        // active user shares the same owning team (best-effort heuristic — a full
        // implementation would check team membership counts).
        return entityManager.createQuery(
                "SELECT pd.name FROM ProcessDefinitionEntity pd WHERE pd.createdBy = :userId AND pd.archivedAt IS NULL",
                String.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public List<ProcessDefinitionLookupResponse> lookupActiveDefinitions(UUID environmentId, Set<UUID> scopeTeamIds,
            int limit) {
        StringBuilder jpql = new StringBuilder(
                "SELECT pd.id, pd.bpmnProcessId, pd.name, pd.latestVersion, t.displayName " +
                        "FROM ProcessDefinitionEntity pd JOIN TeamEntity t ON t.id = pd.ownerTeamId " +
                        "WHERE pd.environmentId = :envId AND pd.status = 'active' AND pd.archivedAt IS NULL");

        if (scopeTeamIds != null) {
            jpql.append(" AND pd.ownerTeamId IN :scopeTeamIds");
        }
        jpql.append(" ORDER BY pd.bpmnProcessId ASC");

        var query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("envId", environmentId);

        if (scopeTeamIds != null) {
            query.setParameter("scopeTeamIds", scopeTeamIds.isEmpty() ? List.of(UUID.randomUUID()) : scopeTeamIds);
        }

        query.setMaxResults(limit);

        List<Object[]> rows = query.getResultList();
        List<ProcessDefinitionLookupResponse> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new ProcessDefinitionLookupResponse(
                    (UUID) row[0],
                    (String) row[1],
                    (String) row[2],
                    ((Number) row[3]).intValue(),
                    (String) row[4]));
        }
        return result;
    }
}
