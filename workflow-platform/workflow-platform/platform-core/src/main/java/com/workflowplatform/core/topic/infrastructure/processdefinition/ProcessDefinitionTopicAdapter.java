package com.workflowplatform.core.topic.infrastructure.processdefinition;

import com.workflowplatform.core.processdefinition.application.port.out.BpmnParserPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessTopicPort;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessTopicReferenceJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessTopicReferenceSpringDataRepository;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.domain.model.Topic;
import com.workflowplatform.core.topic.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.topic.domain.valueobject.TopicDescription;
import com.workflowplatform.core.topic.domain.valueobject.TopicId;
import com.workflowplatform.core.topic.domain.valueobject.TopicName;
import com.workflowplatform.core.topic.domain.valueobject.TopicStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProcessDefinitionTopicAdapter
        implements ProcessTopicPort {

    private final TopicRepositoryPort topics;

    private final ProcessTopicReferenceSpringDataRepository
            references;

    public ProcessDefinitionTopicAdapter(
            TopicRepositoryPort topics,
            ProcessTopicReferenceSpringDataRepository references
    ) {
        this.topics = Objects.requireNonNull(
                topics,
                "topics"
        );

        this.references = Objects.requireNonNull(
                references,
                "references"
        );
    }

    @Override
    public List<ProcessTopicReference> synchronize(
            UUID environmentId,
            UUID processDefinitionId,
            UUID processDefinitionVersionId,
            List<BpmnParserPort.ParsedServiceTask>
                    serviceTasks,
            Instant createdAt
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                processDefinitionId,
                "processDefinitionId is required"
        );

        Objects.requireNonNull(
                processDefinitionVersionId,
                "processDefinitionVersionId is required"
        );

        Objects.requireNonNull(
                createdAt,
                "createdAt is required"
        );

        List<BpmnParserPort.ParsedServiceTask>
                safeServiceTasks =
                serviceTasks == null
                        ? List.of()
                        : List.copyOf(serviceTasks);

        validateServiceTasks(safeServiceTasks);

        List<ProcessTopicReference> synchronizedReferences =
                new ArrayList<>(
                        safeServiceTasks.size()
                );

        for (
                BpmnParserPort.ParsedServiceTask serviceTask
                : safeServiceTasks
        ) {
            String elementId =
                    normalizeRequired(
                            serviceTask.elementId(),
                            "elementId"
                    );

            String elementName =
                    normalizeNullable(
                            serviceTask.elementName()
                    );

            String topicName =
                    normalizeRequired(
                            serviceTask.topicName(),
                            "topicName"
                    );

            Topic topic = findOrCreateTopic(
                    environmentId,
                    topicName,
                    createdAt
            );

            ProcessTopicReferenceJpaEntity
                    reference =
                    references
                            .findByProcessDefinitionVersionIdAndElementId(
                                    processDefinitionVersionId,
                                    elementId
                            )
                            .map(existing ->
                                    validateExistingReference(
                                            existing,
                                            processDefinitionId,
                                            topic.id().value(),
                                            topicName
                                    )
                            )
                            .orElseGet(() ->
                                    createReference(
                                            processDefinitionId,
                                            processDefinitionVersionId,
                                            topic.id().value(),
                                            elementId,
                                            elementName,
                                            createdAt
                                    )
                            );

            synchronizedReferences.add(
                    new ProcessTopicReference(
                            reference.getTopicId(),
                            topicName,
                            reference.getElementId(),
                            reference.getElementName()
                    )
            );
        }

        return List.copyOf(synchronizedReferences);
    }

    private Topic findOrCreateTopic(
            UUID environmentId,
            String topicName,
            Instant createdAt
    ) {
        return topics
                .findByName(
                        environmentId,
                        topicName
                )
                .orElseGet(() ->
                        topics.save(
                                new Topic(
                                        TopicId.of(
                                                UUID.randomUUID()
                                        ),
                                        EnvironmentId.of(
                                                environmentId
                                        ),
                                        TopicName.of(
                                                topicName
                                        ),
                                        TopicDescription.of(
                                                null
                                        ),
                                        TopicStatus.of(
                                                "active"
                                        ),
                                        null,
                                        createdAt,
                                        createdAt
                                )
                        )
                );
    }

    private ProcessTopicReferenceJpaEntity
            createReference(
            UUID processDefinitionId,
            UUID processDefinitionVersionId,
            UUID topicId,
            String elementId,
            String elementName,
            Instant createdAt
    ) {
        ProcessTopicReferenceJpaEntity entity =
                new ProcessTopicReferenceJpaEntity();

        entity.setId(UUID.randomUUID());
        entity.setProcessDefinitionId(
                processDefinitionId
        );
        entity.setProcessDefinitionVersionId(
                processDefinitionVersionId
        );
        entity.setTopicId(topicId);
        entity.setElementId(elementId);
        entity.setElementName(elementName);
        entity.setCreatedAt(createdAt);

        return references.save(entity);
    }

    private ProcessTopicReferenceJpaEntity
            validateExistingReference(
            ProcessTopicReferenceJpaEntity existing,
            UUID expectedProcessDefinitionId,
            UUID expectedTopicId,
            String expectedTopicName
    ) {
        if (!existing
                .getProcessDefinitionId()
                .equals(expectedProcessDefinitionId)) {
            throw new IllegalStateException(
                    "Existing process-topic reference "
                            + "belongs to another "
                            + "process definition"
            );
        }

        if (!existing
                .getTopicId()
                .equals(expectedTopicId)) {
            throw new IllegalStateException(
                    "Service Task '"
                            + existing.getElementId()
                            + "' is already linked to "
                            + "another Topic; expected="
                            + expectedTopicName
            );
        }

        return existing;
    }

    private void validateServiceTasks(
            List<BpmnParserPort.ParsedServiceTask>
                    serviceTasks
    ) {
        for (
                BpmnParserPort.ParsedServiceTask task
                : serviceTasks
        ) {
            Objects.requireNonNull(
                    task,
                    "serviceTask must not be null"
            );

            normalizeRequired(
                    task.elementId(),
                    "elementId"
            );

            normalizeRequired(
                    task.topicName(),
                    "topicName"
            );
        }
    }

    private String normalizeRequired(
            String value,
            String fieldName
    ) {
        Objects.requireNonNull(
                value,
                fieldName + " is required"
        );

        String normalized = value.trim();

        if (normalized.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return normalized;
    }

    private String normalizeNullable(
            String value
    ) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isBlank()
                ? null
                : normalized;
    }
}