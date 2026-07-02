package com.yourplatform.core.systemconfig;

import com.yourplatform.core.common.response.PageResponse;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Service contract for platform operational log queries (UC-47).
 * Implementation proxies requests to the centralized logging backend.
 */
public interface SystemLogService {

    // UC-47: query platform-internal logs by level/module/time range
    PageResponse<Map<String, Object>> list(String environment, Integer page, Integer pageSize, String level,
                                            String module, String search, OffsetDateTime from, OffsetDateTime to);
}
