package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * REST controller for platform operational logs (UC-47).
 * This endpoint proxies to a centralized logging system (e.g. ELK), it does not
 * read from the platform's own relational database.
 */
@RestController
@RequestMapping("/api/v1/system/logs")
@RequiredArgsConstructor
@Tag(name = "System Log", description = "APIs for querying platform-internal operational logs")
public class SystemLogController {

    private final SystemLogService systemLogService;

    @Operation(summary = "Query system logs", description = "UC-47: proxy query to the centralized logging system, filtered by level/module/time range")
    @GetMapping
    public ResponseEntity<PageResponse<Map<String, Object>>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        PageResponse<Map<String, Object>> response = systemLogService.list(environment, page, pageSize, level, module,
                search, from, to);
        return ResponseEntity.ok(response);
    }
}
