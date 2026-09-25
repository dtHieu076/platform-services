package com.workflowplatform.core.processdefinition.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "process_topic_references",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_ptr_version_element",
                        columnNames = {
                                "process_definition_version_id",
                                "element_id"
                        }
                )
        }
)
@Getter
@Setter
public class ProcessTopicReferenceJpaEntity {

    @Id
    @Column(
            name = "id",
            nullable = false,
            updatable = false
    )
    private UUID id;

    @Column(
            name = "process_definition_id",
            nullable = false
    )
    private UUID processDefinitionId;

    @Column(
            name = "process_definition_version_id",
            nullable = false
    )
    private UUID processDefinitionVersionId;

    @Column(
            name = "topic_id",
            nullable = false
    )
    private UUID topicId;

    @Column(
            name = "element_id",
            nullable = false,
            length = 255
    )
    private String elementId;

    @Column(
            name = "element_name",
            length = 255
    )
    private String elementName;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;
}