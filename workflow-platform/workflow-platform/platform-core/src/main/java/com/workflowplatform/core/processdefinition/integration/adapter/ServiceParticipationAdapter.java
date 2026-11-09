package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceProcessReferenceResponse;
import com.workflowplatform.core.integration.integration.port.ServiceParticipationPort;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.integration.TeamLookupPort;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.repository.TopicRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/**
 * Adapter thực thi {@link ServiceParticipationPort} phía processdefinition module.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceParticipationAdapter implements ServiceParticipationPort {

    private final ProcessDefinitionRepository processDefinitions;
    private final ProcessDefinitionVersionRepository versions;
    private final ProcessTopicReferenceRepository topicReferences;
    private final TopicRepository topics;
    private final TeamLookupPort teamLookup;

    // ============================================================
    // ServiceParticipationPort
    // ============================================================

    @Override
    public List<ServiceProcessReferenceResponse> findLatestReferences(
            UUID environmentId, Collection<UUID> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return List.of();
        }
        return buildReferences(environmentId, null, topicIds);
    }

    @Override
    public List<ServiceProcessReferenceResponse> findAllReferencesForProcesses(
            UUID environmentId, Collection<UUID> processDefinitionIds) {
        if (processDefinitionIds == null || processDefinitionIds.isEmpty()) {
            return List.of();
        }
        return buildReferences(environmentId, processDefinitionIds, null);
    }

    @Override
    public List<ServiceProcessReferenceResponse> findAllLatestReferencesInEnvironment(
            UUID environmentId) {
        return buildReferences(environmentId, null, null);
    }

    // ============================================================
    // INTERNAL
    // ============================================================

    private List<ServiceProcessReferenceResponse> buildReferences(
            UUID environmentId,
            Collection<UUID> processDefinitionIds,
            Collection<UUID> topicIds) {

        if (environmentId == null) {
            return List.of();
        }

        // ── Bước 1: load process definitions (env, không archived, có thể filter theo ID) ──
        List<ProcessDefinitionEntity> defs = loadDefinitions(environmentId, processDefinitionIds);
        if (defs.isEmpty()) {
            return List.of();
        }

        // ── Bước 2: resolve latest version entity ID cho mỗi def ──
        //     def.latestVersion là version NUMBER; ta cần version entity ID để query references.
        Map<UUID, UUID> latestVersionIdByDefId = new HashMap<>();
        for (ProcessDefinitionEntity def : defs) {
            versions
                    .findByProcessDefinitionIdAndVersionNumber(def.getId(), def.getLatestVersion())
                    .map(ProcessDefinitionVersionEntity::getId)
                    .ifPresent(vId -> latestVersionIdByDefId.put(def.getId(), vId));
        }
        if (latestVersionIdByDefId.isEmpty()) {
            return List.of();
        }

        // ── Bước 3: load references chỉ thuộc latest version ──
        List<ProcessTopicReferenceEntity> refs = new ArrayList<>();
        for (UUID versionId : new HashSet<>(latestVersionIdByDefId.values())) {
            refs.addAll(
                    topicReferences.findByProcessDefinitionVersionIdOrderByElementIdAsc(versionId));
        }
        if (refs.isEmpty()) {
            return List.of();
        }

        // ── Bước 4: filter theo topicIds nếu có ──
        if (topicIds != null && !topicIds.isEmpty()) {
            Set<UUID> topicIdFilter = Set.copyOf(topicIds);
            refs = refs.stream()
                    .filter(r -> topicIdFilter.contains(r.getTopicId()))
                    .toList();
            if (refs.isEmpty()) {
                return List.of();
            }
        }

        // ── Bước 5: bulk load topic names ──
        Set<UUID> distinctTopicIds = refs.stream()
                .map(ProcessTopicReferenceEntity::getTopicId)
                .collect(Collectors.toSet());
        Map<UUID, String> topicNameById = topics.findAllById(distinctTopicIds).stream()
                .collect(
                        Collectors.toMap(
                                TopicEntity::getId, TopicEntity::getName, (a, b) -> a));

        // ── Bước 6: enrich team names (chỉ distinct team để tránh N+1 thừa) ──
        Map<UUID, ProcessDefinitionEntity> defById = defs.stream()
                .collect(Collectors.toMap(ProcessDefinitionEntity::getId, Function.identity()));

        Set<UUID> teamIds = defs.stream()
                .map(ProcessDefinitionEntity::getOwnerTeamId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, String> teamNameById = resolveTeamNames(teamIds);

        // ── Bước 7: map sang response ──
        List<ServiceProcessReferenceResponse> result = new ArrayList<>(refs.size());
        for (ProcessTopicReferenceEntity ref : refs) {
            ProcessDefinitionEntity def = defById.get(ref.getProcessDefinitionId());
            if (def == null) {
                // Defensive: version/ref không khớp def đã load. Không nên xảy ra vì
                // latestVersionIdByDefId đã đảm bảo FK. Log để debug nếu gặp.
                log.warn(
                        "service_participation_ref_orphan processDefinitionId={} versionId={}",
                        ref.getProcessDefinitionId(),
                        ref.getProcessDefinitionVersionId());
                continue;
            }

            UUID ownerTeamId = def.getOwnerTeamId();
            String ownerTeamName = ownerTeamId == null ? null : teamNameById.get(ownerTeamId);

            result.add(
                    new ServiceProcessReferenceResponse(
                            def.getId(),
                            def.getBpmnProcessId(),
                            def.getName(),
                            def.getStatus(),
                            ownerTeamId,
                            ownerTeamName,
                            def.getLatestVersion(),
                            ref.getTopicId(),
                            topicNameById.get(ref.getTopicId()),
                            ref.getElementId(),
                            ref.getElementName()));
        }
        return List.copyOf(result);
    }

    /**
     * Load process definitions trong 1 environment, chưa archived, có thể filter theo ID.
     *
     * <p>Dùng Specification vì {@link ProcessDefinitionRepository} chưa có method {@code
     * findByEnvironmentIdAndArchivedAtIsNull(..)}. Nếu sau này thêm method đó, đổi implementation
     * để rõ ràng hơn.
     */
    private List<ProcessDefinitionEntity> loadDefinitions(
            UUID environmentId, Collection<UUID> processDefinitionIds) {

        Specification<ProcessDefinitionEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("environmentId"), environmentId));
            predicates.add(cb.isNull(root.get("archivedAt")));
            if (processDefinitionIds != null && !processDefinitionIds.isEmpty()) {
                predicates.add(root.get("id").in(processDefinitionIds));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return processDefinitions.findAll(spec);
    }

    /**
     * Resolve team display names. Bọc try/catch per team để một team lookup fail (cross-module) không
     * làm sập toàn bộ response — trả {@code null} cho team đó, admin vẫn thấy các ref khác.
     */
    private Map<UUID, String> resolveTeamNames(Set<UUID> teamIds) {
        if (teamIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> result = new HashMap<>(teamIds.size());
        for (UUID teamId : teamIds) {
            try {
                String name = teamLookup.displayName(teamId);
                if (name != null && !name.isBlank()) {
                    result.put(teamId, name);
                }
            } catch (RuntimeException ex) {
                log.warn("team_lookup_failed teamId={} error={}", teamId, ex.getMessage());
            }
        }
        return Map.copyOf(result);
    }
}