package com.workflowplatform.core.identityaccess.lookup.service;

import com.workflowplatform.core.identityaccess.lookup.dto.response.IdentityResponse;
import java.util.Optional;
import java.util.UUID;

/**
 * Inbound Port cho module khác tra cứu identity.
 *
 * <p>Read-only. Không expose entity, không cho phép mutate. Caller
 * không cần biết user được lưu ở đâu.
 */
public interface IdentityLookupService {

  Optional<IdentityResponse> findById(UUID id);
}
