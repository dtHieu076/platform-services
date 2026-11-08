package com.workflowplatform.core.identityaccess.organization.service;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationDetailResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationMemberResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationSummaryResponse;
import java.util.List;
import java.util.UUID;

public interface OrganizationQueryService {

  List<OrganizationSummaryResponse> listForUser(UUID userId);

  OrganizationDetailResponse detail(UUID actorUserId, UUID organizationId);

  List<OrganizationMemberResponse> listMembers(UUID actorUserId, UUID organizationId);
}