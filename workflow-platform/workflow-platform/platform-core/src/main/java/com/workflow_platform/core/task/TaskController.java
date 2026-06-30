package com.workflow_platform.core.task;

import com.workflow_platform.core.task.dto.TaskResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
@Tag(name = "Operator Tasks View", description = "Endpoints for system operators to query, track and audit all external task states")
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    @Operation(summary = "Query System Tasks", description = "Returns a paginated list of external tasks records across various execution states (pending, locked, completed, failed).")
    public ApiResponse<List<TaskResponse>> queryTasks(
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) String topicName,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) UUID processInstanceId,
            @RequestParam(required = false) UUID lockedByServiceId,
            @RequestParam(required = false) String createdAfter,
            @RequestParam(required = false) String createdBefore,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(taskService.queryTasks(status, topicId, topicName, processDefinitionId, processInstanceId, lockedByServiceId, createdAfter, createdBefore, sortBy, sortDir, page, pageSize));
    }
}