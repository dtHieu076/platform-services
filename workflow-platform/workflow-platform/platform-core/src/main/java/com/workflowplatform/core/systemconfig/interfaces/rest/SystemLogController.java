package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.SystemLogRestMapper;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system-logs")
public class SystemLogController {

    private final QuerySystemLogsUseCase query;
    private final SystemLogRestMapper mapper;

    public SystemLogController(QuerySystemLogsUseCase query, SystemLogRestMapper mapper) {
        this.query = query;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<?> query(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                mapper.toResponse(query.execute(new SystemLogQuery(environment, page, pageSize, level, source, null, from, to)))
        ));
    }
}