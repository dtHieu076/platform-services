package com.workflowplatform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for process_instance_elements (shadow table, DB spec section 3.3).
 */
public interface ProcessInstanceElementRepository extends JpaRepository<ProcessInstanceElementEntity, UUID> {

    List<ProcessInstanceElementEntity> findByProcessInstanceIdAndState(UUID processInstanceId, String state);

    Optional<ProcessInstanceElementEntity> findByProcessInstanceIdAndElementInstanceKeyAndState(
            UUID processInstanceId, long elementInstanceKey, String state);

    List<ProcessInstanceElementEntity> findByProcessInstanceIdOrderByEnteredAtAsc(UUID processInstanceId);

    long countByProcessInstanceIdAndState(UUID processInstanceId, String state);
}
