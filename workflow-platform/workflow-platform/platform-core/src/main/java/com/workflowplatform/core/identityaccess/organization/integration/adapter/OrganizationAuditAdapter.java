package com.workflowplatform.core.identityaccess.organization.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationAuditAdapter implements OrganizationAuditPort {

    private static final String RESOURCE_TYPE = "organization";

    private final AuditLogWriter writer;

    @Override
    public void recordOrganizationCreated(UUID actorId, UUID organizationId, String slug) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "organization.create",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        slug,
                        null,
                        Map.of("slug", safe(slug)),
                        "Organization created",
                        null,
                        null));
    }

    @Override
    public void recordOrganizationUpdated(UUID actorId, UUID organizationId, String slug) {
        writer.write(
                AppendAuditLogRequest.forUserSimple(
                        actorId,
                        "organization.update",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        slug,
                        "Organization metadata updated",
                        null,
                        null));
    }

    @Override
    public void recordOrganizationDeleted(UUID actorId, UUID organizationId, String slug) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "organization.delete",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        slug,
                        Map.of("deleted", false),
                        Map.of("deleted", true),
                        "Organization deleted",
                        null,
                        null));
    }

    @Override
    public void recordMemberInvited(
            UUID actorId, UUID organizationId, String invitedEmail, String role) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "organization.member_invite",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        invitedEmail,
                        null,
                        Map.of("email", safe(invitedEmail), "role", safe(role)),
                        "Member invited",
                        null,
                        null));
    }

    @Override
    public void recordMemberJoined(UUID userId, UUID organizationId, String role) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        userId,
                        "organization.member_joined",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        userId.toString(),
                        null,
                        Map.of("role", safe(role)),
                        "Member joined organization",
                        null,
                        null));
    }

    @Override
    public void recordMemberRoleChanged(
            UUID actorId, UUID organizationId, UUID userId, String oldRole, String newRole) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "organization.member_role_change",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        userId.toString(),
                        Map.of("role", safe(oldRole)),
                        Map.of("role", safe(newRole)),
                        "Member role changed",
                        null,
                        null));
    }

    @Override
    public void recordMemberRemoved(UUID actorId, UUID organizationId, UUID userId) {
        writer.write(
                AppendAuditLogRequest.forUserAction(
                        actorId,
                        "organization.member_remove",
                        RESOURCE_TYPE,
                        organizationId.toString(),
                        userId.toString(),
                        Map.of("status", "active"),
                        Map.of("status", "removed"),
                        "Member removed",
                        null,
                        null));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}