package com.workflowplatform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ProcessTagRepository extends JpaRepository<ProcessTagEntity, UUID> {

    @Query("SELECT tm.name FROM ProcessTagEntity pt JOIN TagMasterEntity tm ON pt.tagMasterId = tm.id WHERE pt.processDefinitionId = :id")
    List<String> findTagNamesByProcessDefinitionId(@Param("id") UUID id);

    @Modifying
    @Query("DELETE FROM ProcessTagEntity t WHERE t.processDefinitionId = :processDefinitionId")
    void deleteByProcessDefinitionId(@Param("processDefinitionId") UUID processDefinitionId);
}