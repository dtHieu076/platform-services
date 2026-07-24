package com.workflowplatform.core.common.audit;

import java.util.UUID;

/**
 * Shared component responsible for writing entries into the append-only
 * "audit_logs" table. Every feature service must call this instead of
 * inserting AuditLogEntity directly, so the write contract stays consistent
 * platform-wide (see DB spec section 3.8).
 */
public interface AuditLogWriter {

    /**
     * Writes one audit log entry.
     *
     * @param environmentId  environment the action happened in (nullable for global actions)
     * @param action         action code, e.g. "process.deploy" (see API spec appendix 4.2)
     * @param resourceType   type of the affected resource, e.g. "process_definition"
     * @param resourceId     id of the affected resource (platform UUID as string)
     * @param resourceName   human readable name of the resource at the time of the action
     * @param beforeState    JSON snapshot before the change (nullable)
     * @param afterState     JSON snapshot after the change (nullable)
     * @param reason         reason for the change (mandatory for high-risk actions)
     */
    void write(UUID environmentId, String action, String resourceType, String resourceId,
               String resourceName, Object beforeState, Object afterState, String reason);
}
