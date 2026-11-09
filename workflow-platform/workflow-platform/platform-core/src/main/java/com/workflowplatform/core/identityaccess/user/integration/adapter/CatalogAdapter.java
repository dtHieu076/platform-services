package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.identityaccess.user.integration.port.CatalogPort;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CatalogAdapter implements CatalogPort {

    private final LookupService lookup;

    @Override
    public boolean allRolesExist(Set<String> roleNames) {
        // Placeholder — role catalog tĩnh, mọi role đều hợp lệ.
        return true;
    }

    @Override
    public boolean allTeamsExist(Set<UUID> teamIds) {
        if (teamIds == null || teamIds.isEmpty()) {
            return true;
        }
        return teamIds.stream().allMatch(id -> lookup.findTeamById(id).isPresent());
    }
}