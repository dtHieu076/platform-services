package com.workflowplatform.core.identityaccess.team.application.view;

import java.util.UUID;

public record TeamLookupView(
        UUID id,
        String name,
        String displayName
) {}
