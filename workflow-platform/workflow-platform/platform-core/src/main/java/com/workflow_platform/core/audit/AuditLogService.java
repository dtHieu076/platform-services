package com.workflow_platform.core.audit;

import com.workflow_platform.core.audit.dto.AuditLogResponse;
import java.util.List;
import java.util.UUID;

public interface AuditLogService {
    List<AuditLogResponse> queryAuditLogs(UUID actorUserId, String action, String resourceType, String resourceId, String from, String to, int page, int pageSize);
}