package com.workflowplatform.core.identityaccess.team.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.identityaccess.team.integration.port.TeamAuditPort;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class TeamAuditAdapter implements TeamAuditPort {

    private final AuditLogWriter auditLogWriter;

    @Override
    public void teamCreated(
            UUID actorId, UUID teamId, String name, String displayName, Map<String, Object> details) {

        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "team.create",
                        "team",
                        teamId.toString(),
                        displayName,
                        null,
                        details,
                        "Team created successfully",
                        null,
                        null));
    }

    @Override
    public void teamUpdated(
            UUID actorId,
            UUID teamId,
            String displayName,
            Map<String, Object> beforeState,
            Map<String, Object> afterState) {

        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "team.update",
                        "team",
                        teamId.toString(),
                        displayName,
                        beforeState,
                        afterState,
                        "Team details updated",
                        null,
                        null));
    }

    @Override
    public void teamDeleted(UUID actorId, UUID teamId, String name, String reason) {
        auditLogWriter.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "team.delete",
                        "team",
                        teamId.toString(),
                        name,
                        Map.of("deleted", false),
                        Map.of("deleted", true),
                        reason,
                        null,
                        null));
    }
}