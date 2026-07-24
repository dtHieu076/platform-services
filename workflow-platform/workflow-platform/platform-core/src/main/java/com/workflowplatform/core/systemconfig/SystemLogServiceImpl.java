package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.infrastructure.http.HttpProbeService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Implements UC-47 by proxying queries to a centralized logging backend
 * (e.g. Elasticsearch/ELK). Platform-core never writes application logs
 * into its own relational database.
 */
@Service
@RequiredArgsConstructor
public class SystemLogServiceImpl implements SystemLogService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${platform.logging.query-endpoint}")
    private String logQueryEndpoint;

    @Override
    public PageResponse<Map<String, Object>> list(String environment, Integer page, Integer pageSize, String level,
            String module, String search, Instant from, Instant to) {
        // Step 1: build the query URI against the centralized logging backend
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(logQueryEndpoint)
                .queryParam("environment", environment)
                .queryParam("page", page)
                .queryParam("pageSize", pageSize);
        if (level != null)
            builder.queryParam("level", level);
        if (module != null)
            builder.queryParam("module", module);
        if (search != null)
            builder.queryParam("q", search);
        if (from != null)
            builder.queryParam("from", from);
        if (to != null)
            builder.queryParam("to", to);

        // Step 2: call the logging backend and map its paginated response
        @SuppressWarnings("unchecked")
        Map<String, Object> raw = restTemplate.getForObject(builder.toUriString(), Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = raw == null ? List.of()
                : (List<Map<String, Object>>) raw.getOrDefault("items", List.of());
        long totalItems = raw == null ? 0 : ((Number) raw.getOrDefault("totalItems", 0)).longValue();

        // Step 3: wrap into the standard page envelope
        return PageResponse.of(items, page, pageSize, totalItems);
    }
}
