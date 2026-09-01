package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.UUID;

/**
 * Outbound Port: Đếm các chỉ số vận hành thời gian thực từ Shadow DB.
 */
public interface ProcessInstanceCounterPort {

    /**
     * Đếm tổng số instance đang ở trạng thái RUNNING thuộc về Process Definition.
     */
    long countRunningByDefinitionId(UUID processDefinitionId);

    /**
     * Đếm tổng số sự cố (Incidents) đang ở trạng thái OPEN thuộc về Process
     * Definition.
     */
    long countOpenIncidentsByDefinitionId(UUID processDefinitionId);
}