package com.workflowplatform.core.identityaccess.team.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TeamAuditAdapter implements TeamAuditPort {

    private static final Logger log = LoggerFactory.getLogger(TeamAuditAdapter.class);

    private final AuditLogWriter auditLogWriter;

    public TeamAuditAdapter(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Override
    public void teamCreated(UUID actorId, UUID teamId, String name, String displayName, Map<String, Object> details) {
        log.info("audit_action=team.create actorId={} teamId={} slug={}", actorId, teamId, name);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "team.create",
                "team",
                teamId.toString(),
                displayName,
                null,
                details,
                "Team created successfully",
                null,
                null
        ));
    }

    @Override
    public void teamUpdated(UUID actorId, UUID teamId, String displayName, Map<String, Object> beforeState, Map<String, Object> afterState) {
        log.info("audit_action=team.update actorId={} teamId={} displayName={}", actorId, teamId, displayName);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "team.update",
                "team",
                teamId.toString(),
                displayName,
                beforeState,
                afterState,
                "Team details updated",
                null,
                null
        ));
    }

    @Override
    public void teamDeleted(UUID actorId, UUID teamId, String name, String reason) {
        log.info("audit_action=team.delete actorId={} teamId={} slug={} reason={}", actorId, teamId, name, reason);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "team.delete",
                "team",
                teamId.toString(),
                name,
                Map.of("deleted", false),
                Map.of("deleted", true),
                reason,
                null,
                null
        ));
    }
}
