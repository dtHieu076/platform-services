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
    private Long elementInstanceKey;

    @Column(name = "element_id", nullable = false)
    private String elementId;

    @Column(name = "element_name")
    private String elementName;

    @Column(name = "element_type", nullable = false, length = 100)
    private String elementType;

    @Column(name = "state", nullable = false, length = 50)
    private String state;

    @Column(name = "entered_at", nullable = false)
    private Instant enteredAt;

    @Column(name = "exited_at")
    private Instant exitedAt;

    @Column(name = "assignee_service_id")
    private UUID assigneeServiceId;

    @Column(name = "position", nullable = false)
    private Long position = 0L;
}
