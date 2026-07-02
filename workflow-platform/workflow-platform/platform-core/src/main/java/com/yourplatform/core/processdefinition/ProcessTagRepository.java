package com.yourplatform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Repository for process_tags (UC-12). */
public interface ProcessTagRepository extends JpaRepository<ProcessTagEntity, UUID> {

    List<ProcessTagEntity> findAllByProcessDefinitionIdIn(List<UUID> processDefinitionIds);

    @Modifying
    @Query("DELETE FROM ProcessTagEntity t WHERE t.processDefinitionId = :processDefinitionId")
    void deleteByProcessDefinitionId(@Param("processDefinitionId") UUID processDefinitionId);
}
