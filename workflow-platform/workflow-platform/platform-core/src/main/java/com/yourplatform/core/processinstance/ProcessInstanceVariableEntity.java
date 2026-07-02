package com.yourplatform.core.processinstance;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * NEW TABLE (replaces GET /process-instance/:id/variables of Camunda 7). Current-value
 * snapshot synced from Zeebe VARIABLE/VARIABLE_DOCUMENT records. Known limitation (DB
 * spec Â§3.3): no scope-merge logic yet â€” API returns all rows keyed by scope_element_instance_key.
 */
@Getter
@Setter
@Entity
@Table(name = "process_instance_variables", uniqueConstraints = @jakarta.persistence.UniqueConstraint(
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
    private Object currentValue; // plain JSON value

    @Column(name = "scope_element_instance_key", nullable = false)
    private Long scopeElementInstanceKey;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
