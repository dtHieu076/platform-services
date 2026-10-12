package com.workflowplatform.core.identityaccess.team.dto.response;

import java.util.UUID;

public record TeamLookupResponse(UUID id, String name, String displayName) {}
