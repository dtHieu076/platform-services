package com.workflowplatform.core.identityaccess.lookup;

import com.workflowplatform.core.identityaccess.lookup.LookupContracts.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.LookupContracts.TeamLookupResponse;
import java.util.Optional;
import java.util.UUID;

/**
 * Inbound Port cho module khác tra cứu identity và team.
 *
 * <p>Read-only. Không expose entity. Caller không cần biết dữ liệu được lưu ở đâu.
 */
public interface LookupService {

    Optional<IdentityResponse> findIdentityById(UUID id);

    Optional<TeamLookupResponse> findTeamById(UUID id);
}