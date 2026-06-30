package com.workflow_platform.core.audit;

import com.workflow_platform.core.audit.dto.AuditLogResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "Endpoints for retrieving administrative action logs and system access trail")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Query Audit Logs", description = "Enables looking up historical, append-only logs of critical operations filtered by actor, target resource, and date range.")
    public ApiResponse<List<AuditLogResponse>> queryAuditLogs(
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String resourceId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(auditLogService.queryAuditLogs(actorUserId, action, resourceType, resourceId, from, to, page, pageSize));
    }
}