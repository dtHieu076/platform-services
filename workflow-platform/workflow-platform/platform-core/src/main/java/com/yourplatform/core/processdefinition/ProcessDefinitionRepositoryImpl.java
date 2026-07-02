package com.yourplatform.core.processdefinition;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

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
}
