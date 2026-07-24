package com.workflowplatform.core.auditlog;

import com.workflowplatform.core.auditlog.dto.AuditLogResponse;

import java.util.List;
import java.util.Map;

/** Custom fragment for AuditLogRepository. */
public interface AuditLogRepositoryCustom {

    /** Maps an AuditLogEntity into the API-facing response, resolving the actor's display name. */
    AuditLogResponse toResponse(AuditLogEntity entity);

    /** UC-20: variable-change history for a resource (used with action = 'instance.variable_update'). */
    List<Map<String, Object>> findByResourceTypeAndResourceIdAndAction(String resourceType, String resourceId, String action);

    /** UC-20: every admin action on a resource except the given one (used to exclude variable updates already covered). */
    List<Map<String, Object>> findByResourceTypeAndResourceIdAndActionNot(String resourceType, String resourceId, String excludedAction);
}
