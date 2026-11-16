package com.workflowplatform.core.identityaccess.organization.service;

import java.util.UUID;

public interface OrganizationMemberCommandService {

  void changeRole(UUID actorUserId, UUID organizationId, UUID targetUserId, String role);

  void remove(UUID actorUserId, UUID organizationId, UUID targetUserId);

  void leave(UUID actorUserId, UUID organizationId);

  void transferOwnership(UUID actorUserId, UUID organizationId, UUID newOwnerUserId);
}
