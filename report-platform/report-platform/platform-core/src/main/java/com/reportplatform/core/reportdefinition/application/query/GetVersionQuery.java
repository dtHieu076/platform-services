package com.reportplatform.core.reportdefinition.application.query;

import java.util.UUID;

public record GetVersionQuery(UUID definitionId, UUID versionId) {}
