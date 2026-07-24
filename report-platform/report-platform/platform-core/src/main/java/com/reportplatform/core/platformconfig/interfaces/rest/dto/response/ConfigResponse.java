package com.reportplatform.core.platformconfig.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConfigResponse(
        UUID id, String key, String value, ConfigValueType type, String description,
        Instant updatedAt
) {}
