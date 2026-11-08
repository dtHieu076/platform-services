package com.workflowplatform.core.identityaccess.organization.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "organization_members")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationMemberEntity {

    public static final String ROLE_OWNER = "owner";
    public static final String ROLE_MEMBER = "member";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_INVITED = "invited";
    public static final String STATUS_REMOVED = "removed";

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role", nullable = false, length = 16)
    private String role;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "invited_by")
    private UUID invitedBy;

    @Column(name = "invited_at")
    private Instant invitedAt;

    @Column(name = "joined_at")
    private Instant joinedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static OrganizationMemberEntity createActive(
            UUID organizationId, UUID userId, String role, Instant now) {
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(now, "now");

        OrganizationMemberEntity entity = new OrganizationMemberEntity();
        entity.setId(UUID.randomUUID());
        entity.setOrganizationId(organizationId);
        entity.setUserId(userId);
        entity.setRole(validateRole(role));
        entity.setStatus(STATUS_ACTIVE);
        entity.setJoinedAt(now);
        return entity;
    }

    public static OrganizationMemberEntity createInvited(
            UUID organizationId, UUID userId, String role, UUID invitedBy, Instant now) {
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(invitedBy, "invitedBy");
        Objects.requireNonNull(now, "now");

        OrganizationMemberEntity entity = new OrganizationMemberEntity();
        entity.setId(UUID.randomUUID());
        entity.setOrganizationId(organizationId);
        entity.setUserId(userId);
        entity.setRole(validateRole(role));
        entity.setStatus(STATUS_INVITED);
        entity.setInvitedBy(invitedBy);
        entity.setInvitedAt(now);
        return entity;
    }

    public void acceptInvitation(Instant now) {
        if (!STATUS_INVITED.equalsIgnoreCase(this.status)) {
            return;
        }
        this.status = STATUS_ACTIVE;
        this.joinedAt = Objects.requireNonNull(now, "now");
    }

    public void changeRole(String nextRole) {
        ensureActive();
        this.role = validateRole(nextRole);
    }

    public void promoteToOwner() {
        ensureActive();
        this.role = ROLE_OWNER;
    }

    public void demoteToMember() {
        ensureActive();
        this.role = ROLE_MEMBER;
    }

    public void remove() {
        if (STATUS_REMOVED.equalsIgnoreCase(this.status))
            return;
        this.status = STATUS_REMOVED;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(this.status);
    }

    public boolean isOwner() {
        return ROLE_OWNER.equalsIgnoreCase(this.role);
    }

    private void ensureActive() {
        if (!isActive()) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "ORGANIZATION_MEMBER_NOT_ACTIVE");
        }
    }

    private static String validateRole(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "MEMBER_ROLE_REQUIRED");
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.equals(ROLE_OWNER) && !normalized.equals(ROLE_MEMBER)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "MEMBER_ROLE_INVALID");
        }
        return normalized;
    }
}