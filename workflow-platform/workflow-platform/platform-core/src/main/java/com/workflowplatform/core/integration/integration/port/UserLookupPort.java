package com.workflowplatform.core.integration.integration.port;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface UserLookupPort {

  Optional<UserSummary> findById(UUID userId);

  Map<UUID, UserSummary> findAllByIds(Collection<UUID> ids);

  record UserSummary(UUID id, String email, String displayName) {}
}
