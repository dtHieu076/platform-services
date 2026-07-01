package com.yourplatform.core.processdefinition;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "process_tags", uniqueConstraints = @jakarta.persistence.UniqueConstraint(
        columnNames = {"process_definition_id", "tag"}))
public class ProcessTagEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "tag", nullable = false, length = 100)
    private String tag;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
