package com.yourplatform.core.auditlog;

import com.yourplatform.core.auditlog.dto.AuditLogResponse;
import com.yourplatform.core.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * REST controller for Audit Log queries (UC-51). Read-only, the underlying
 * table is append-only and never updated or deleted.
 */
@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit Log", description = "APIs for querying the append-only administrative audit trail")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @Operation(summary = "Query audit logs", description = "UC-51: list administrative actions filtered by user/action/resource/time range")
    @GetMapping
    public ResponseEntity<PageResponse<AuditLogResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) OffsetDateTime createdAfter,
            @RequestParam(required = false) OffsetDateTime createdBefore) {
        PageResponse<AuditLogResponse> response = auditLogService.list(environment, page, pageSize, actorUserId,
                action, resourceType, createdAfter, createdBefore);
        return ResponseEntity.ok(response);
    }
}
