package com.workflowplatform.core.incident;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

/**
 * Repository for the incidents shadow table (UC-25 -> UC-29). Note: incidents
 * has no environment_id column of its own (DB spec section 3.4) — environment
 * scoping is always resolved via a join through process_instances, handled
 * in the custom fragment below.
 */
public interface IncidentRepository extends JpaRepository<IncidentEntity, UUID>,
        JpaSpecificationExecutor<IncidentEntity>, IncidentRepositoryCustom {

    List<IncidentEntity> findByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

    List<IncidentEntity> findByProcessInstanceIdOrderByCreatedAtAsc(UUID processInstanceId);

    long countByProcessInstanceIdAndStatus(UUID processInstanceId, String status);
}
