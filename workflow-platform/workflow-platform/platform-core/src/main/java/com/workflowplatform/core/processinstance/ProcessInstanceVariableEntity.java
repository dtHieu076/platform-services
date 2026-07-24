package com.workflowplatform.core.processinstance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "process_instance_variables",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"process_instance_id", "variable_name", "scope_element_instance_key"}))
public class ProcessInstanceVariableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "process_instance_id", nullable = false)
    private UUID processInstanceId;

    @Column(name = "variable_name", nullable = false)
    private String variableName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "current_value", nullable = false, columnDefinition = "jsonb")
    private Object currentValue;

    @Column(name = "scope_element_instance_key", nullable = false)
    private Long scopeElementInstanceKey;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "position", nullable = false)
    private Long position = 0L;
}
