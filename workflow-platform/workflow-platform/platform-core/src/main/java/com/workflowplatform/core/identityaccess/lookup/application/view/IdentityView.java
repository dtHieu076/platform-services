package com.workflowplatform.core.identityaccess.lookup.application.view;

import java.util.UUID;

public record IdentityView(UUID id, String email, String displayName, boolean disabled, java.util.Set<String> roles, java.util.Set<UUID> teamScopeIds) {
    public UUID getId(){return id;}
    public String getEmail(){return email;}
    public String getDisplayName(){return displayName;}
    public String getStatus(){return disabled?"disabled":"active";}
}
