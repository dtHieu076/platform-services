package com.workflowplatform.core.identityaccess.organization.mapper;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationMemberResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationSummaryResponse;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationInvitationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;

public final class OrganizationMapper {
    private OrganizationMapper() {
    }

    public static OrganizationResponse toResponse(OrganizationEntity e) {
        if (e == null)
            return null;
        return new OrganizationResponse(
                e.getId(),
                e.getName(),
                e.getSlug(),
                e.getOwnerUserId(),
                e.getPlan(),
                e.getStatus(),
                e.getCreatedAt(),
                e.getUpdatedAt());
    }

    public static OrganizationSummaryResponse toSummary(
            OrganizationEntity org, OrganizationMemberEntity member, boolean isDefault) {
        if (org == null || member == null)
            return null;
        return new OrganizationSummaryResponse(
                org.getId(), org.getName(), org.getSlug(), member.getRole(), isDefault);
    }

    public static OrganizationMemberResponse toMemberResponse(
            OrganizationMemberEntity m, String email, String displayName) {
        if (m == null)
            return null;
        return new OrganizationMemberResponse(
                m.getId(),
                m.getUserId(),
                email,
                displayName,
                m.getRole(),
                m.getStatus(),
                m.getJoinedAt(),
                m.getInvitedAt());
    }

    public static InvitationResponse toInvitationResponse(OrganizationInvitationEntity i) {
        if (i == null)
            return null;
        return new InvitationResponse(
                i.getId(),
                i.getEmail(),
                i.getRole(),
                i.getInvitedBy(),
                i.getExpiresAt(),
                i.getCreatedAt());
    }
}