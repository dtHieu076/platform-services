package com.reportplatform.core.provider.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CallbackTestResponse(
        String callbackUrl,
        boolean reachable,
        Integer statusCode,
        Long responseTimeMs,
        boolean httpsWarning,
        String message
) {}
