package com.workflowplatform.core.identityaccess.lookup.dto.response;

import java.util.UUID;

/**
 * Cross-module read projection cho Team.
 *
 * <p>Chỉ chứa 3 field tối thiểu để hiển thị và validate existence. Không
 * lộ ownership summary, description, timestamps — những thứ đó thuộc về
 * module team và đi qua {@code TeamQueryService}.
 */
public record TeamLookupResponse(UUID id, String name, String displayName) {}
