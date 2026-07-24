package com.reportplatform.core.platformconfig.application.view;

import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

import java.time.Instant;
import java.util.UUID;

public record ConfigView(
        UUID id, String key, String value, ConfigValueType type, String description,
        Instant updatedAt
) {}
