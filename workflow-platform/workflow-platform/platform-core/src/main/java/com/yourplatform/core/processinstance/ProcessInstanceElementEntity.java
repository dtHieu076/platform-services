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

/**
 * NEW TABLE (replaces GET /activity-instance of Camunda 7). Every element instance
 * ever activated, synced from Zeebe PROCESS_INSTANCE records. state='active' rows =
 * current state; all rows ordered by entered_at = full history (UC-16, UC-20, UC-22).
 */
@Getter
@Setter
@Entity
@Table(name = "process_instance_elements")
public class ProcessInstanceElementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "process_instance_id", nullable = false)
    private UUID processInstanceId;

    @Column(name = "element_instance_key", nullable = false, unique = true)
    private Long elementInstanceKey; // required for Modify Process Instance (UC-22)

    @Column(name = "element_id", nullable = false)
    private String elementId;

    @Column(name = "element_name")
    private String elementName;

    @Column(name = "element_type", nullable = false, length = 100)
    private String elementType; // BpmnElementType: SERVICE_TASK, EXCLUSIVE_GATEWAY, ...

    @Column(name = "state", nullable = false, length = 50)
    private String state; // active/completed/terminated

    @Column(name = "entered_at", nullable = false)
    private Instant enteredAt;

    @Column(name = "exited_at")
    private Instant exitedAt;

    @Column(name = "assignee_service_id")
    private UUID assigneeServiceId; // enrich: which service processed the linked job
}
