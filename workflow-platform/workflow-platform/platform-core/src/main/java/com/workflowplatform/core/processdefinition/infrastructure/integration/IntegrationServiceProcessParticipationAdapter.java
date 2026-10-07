package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.ServiceProcessParticipationPort;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.application.view.ServiceProcessReferenceView;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionVersionSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessTopicReferenceSpringDataRepository;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class IntegrationServiceProcessParticipationAdapter
        implements ServiceProcessParticipationPort {
    private final ProcessDefinitionSpringDataRepository definitions;
    private final ProcessDefinitionVersionSpringDataRepository versions;
    private final ProcessTopicReferenceSpringDataRepository references;
    private final TeamLookupPort teams;

    public IntegrationServiceProcessParticipationAdapter(
            ProcessDefinitionSpringDataRepository definitions,
            ProcessDefinitionVersionSpringDataRepository versions,
            ProcessTopicReferenceSpringDataRepository references,
            TeamLookupPort teams
    ) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.versions = Objects.requireNonNull(versions, "versions");
        this.references = Objects.requireNonNull(references, "references");
        this.teams = Objects.requireNonNull(teams, "teams");
    }

    @Override
    public List<ServiceProcessReferenceView> findLatestReferences(
            UUID environmentId,
            Collection<UUID> topicIds
    ) {
        Objects.requireNonNull(environmentId, "environmentId");
        if (topicIds == null || topicIds.isEmpty()) {
            return List.of();
        }
        Set<UUID> requestedTopicIds = Set.copyOf(topicIds);
        return definitions.findAll().stream()
                .filter(definition -> environmentId.equals(definition.getEnvironmentId()))
                .flatMap(definition -> versions
                        .findByProcessDefinitionIdAndVersionNumber(
                                definition.getId(),
                                definition.getLatestVersion()
                        )
                        .stream()
                        .flatMap(version -> references
                                .findByProcessDefinitionVersionIdOrderByElementIdAsc(version.getId())
                                .stream()
                                .filter(reference -> requestedTopicIds.contains(reference.getTopicId()))
                                .map(reference -> new ServiceProcessReferenceView(
                                        definition.getId(),
                                        definition.getBpmnProcessId(),
                                        definition.getName(),
                                        definition.getStatus(),
                                        definition.getOwnerTeamId(),
                                        definition.getOwnerTeamId() == null
                                                ? null
                                                : teams.findSummary(definition.getOwnerTeamId())
                                                        .map(summary -> summary.displayName())
                                                        .orElse(null),
                                        definition.getLatestVersion(),
                                        reference.getTopicId(),
                                        reference.getElementId(),
                                        reference.getElementName()
                                ))))
                .toList();
    }
}

