package com.workflowplatform.core.identityaccess.lookup.service;

import com.workflowplatform.core.identityaccess.lookup.dto.response.TeamLookupResponse;
import java.util.Optional;
import java.util.UUID;

/**
 * Inbound Port cho module khác tra cứu team.
 *
 * <p>Read-only. Caller không cần biết team được lưu ở đâu, cũng không
 * cần biết TeamEntity có những field gì ngoài 3 field lookup.
 */
public interface TeamLookupService {

  Optional<TeamLookupResponse> findById(UUID id);
}
