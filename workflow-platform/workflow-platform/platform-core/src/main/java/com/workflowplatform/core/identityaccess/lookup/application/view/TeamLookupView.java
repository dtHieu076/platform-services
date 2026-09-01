package com.workflowplatform.core.identityaccess.lookup.application.view;

import java.util.UUID;

public record TeamLookupView(UUID id, String name, String displayName) {
    public UUID getId(){return id;}
    public String getName(){return name;}
    public String getDisplayName(){return displayName;}
}
