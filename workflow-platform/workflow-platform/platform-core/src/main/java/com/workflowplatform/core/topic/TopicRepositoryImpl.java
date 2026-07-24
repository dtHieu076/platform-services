package com.workflowplatform.core.topic;

import com.workflowplatform.core.topic.dto.TopicResponse;
import com.workflowplatform.core.user.TeamEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/** Default implementation of {@link TopicRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class TopicRepositoryImpl implements TopicRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<TopicEntity> searchTopics(UUID environmentId, String search, UUID ownerTeamId, Pageable pageable) {
        // Step 1: build the base JPQL with optional filters
        StringBuilder jpql = new StringBuilder("SELECT t FROM TopicEntity t WHERE t.environmentId = :environmentId");
        StringBuilder countJpql = new StringBuilder(
                "SELECT COUNT(t) FROM TopicEntity t WHERE t.environmentId = :environmentId");
        if (search != null && !search.isBlank()) {
            jpql.append(" AND LOWER(t.name) LIKE :search");
            countJpql.append(" AND LOWER(t.name) LIKE :search");
        }
        if (ownerTeamId != null) {
            jpql.append(" AND t.ownerTeamId = :ownerTeamId");
            countJpql.append(" AND t.ownerTeamId = :ownerTeamId");
        }

        // Step 2: execute the content query with pagination
        TypedQuery<TopicEntity> query = entityManager.createQuery(jpql.toString(), TopicEntity.class)
                .setParameter("environmentId", environmentId);
        TypedQuery<Long> countQuery = entityManager.createQuery(countJpql.toString(), Long.class)
                .setParameter("environmentId", environmentId);
        if (search != null && !search.isBlank()) {
            query.setParameter("search", "%" + search.toLowerCase() + "%");
            countQuery.setParameter("search", "%" + search.toLowerCase() + "%");
        }
        if (ownerTeamId != null) {
            query.setParameter("ownerTeamId", ownerTeamId);
            countQuery.setParameter("ownerTeamId", ownerTeamId);
        }
        query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());

        // Step 3: wrap into a Spring Data Page
        List<TopicEntity> content = query.getResultList();
        long total = countQuery.getSingleResult();
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public TopicResponse toResponse(TopicEntity entity) {
        // Step 1: resolve the owning team display name
        TeamEntity team = entity.getOwnerTeamId() == null ? null
                : entityManager.find(TeamEntity.class, entity.getOwnerTeamId());

        // Step 2: resolve the retry/timeout configuration, if present
        TopicConfigEntity config = entityManager.createQuery(
                "SELECT c FROM TopicConfigEntity c WHERE c.topicId = :topicId", TopicConfigEntity.class)
                .setParameter("topicId", entity.getId())
                .getResultList().stream().findFirst().orElse(null); // Đã thay đổi thành .getResultList().stream()

        // Step 3: count how many process definitions currently reference this topic via
        // active jobs
        Long usedByProcessCount = entityManager.createQuery(
                "SELECT COUNT(DISTINCT pi.processDefinitionId) FROM JobEntity j " +
                        "JOIN ProcessInstanceEntity pi ON pi.id = j.processInstanceId WHERE j.topicId = :topicId",
                Long.class)
                .setParameter("topicId", entity.getId())
                .getSingleResult();

        // Step 4: build the response DTO
        TopicResponse dto = new TopicResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
        dto.setLockTimeoutMs(config == null ? null : config.getLockTimeoutMs());
        dto.setRetryMaxCount(config == null ? null : config.getRetryMaxCount());
        dto.setUsedByProcessCount(usedByProcessCount == null ? 0 : usedByProcessCount.intValue());
        return dto;
    }

    @Override
    public List<UUID> findExistingIdsIn(UUID environmentId, List<UUID> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT t.id FROM TopicEntity t WHERE t.environmentId = :environmentId AND t.id IN :ids", UUID.class)
                .setParameter("environmentId", environmentId)
                .setParameter("ids", topicIds)
                .getResultList();
    }
}