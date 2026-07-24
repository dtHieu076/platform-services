package com.workflowplatform.core.processinstance;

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

/**
 * UC-22 â€” highest-risk use case. from_element_instance_key (not activity id, unlike
 * Camunda 7) since Zeebe ModifyProcessInstance needs the exact running instance of the
 * element (multi-instance / parallel branches may have several). No camunda_operation_id:
 * ModifyProcessInstanceCommand is synchronous gRPC â€” success returns empty, failure throws.
 */
@Getter
@Setter
@Entity
@Table(name = "instance_token_moves")
public class InstanceTokenMoveEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "process_instance_id", nullable = false)
    private UUID processInstanceId;

    @Column(name = "from_element_instance_key", nullable = false)
    private Long fromElementInstanceKey;

    @Column(name = "from_element_id", nullable = false)
    private String fromElementId;

    @Column(name = "from_element_name")
    private String fromElementName;

    @Column(name = "to_element_id", nullable = false)
    private String toElementId;

    @Column(name = "to_element_name")
    private String toElementName;

    @Column(name = "move_reason", nullable = false, columnDefinition = "TEXT")
    private String moveReason;

    @Column(name = "moved_by", nullable = false)
    private UUID movedBy;

    @Column(name = "moved_at", nullable = false)
    private Instant movedAt;
}
