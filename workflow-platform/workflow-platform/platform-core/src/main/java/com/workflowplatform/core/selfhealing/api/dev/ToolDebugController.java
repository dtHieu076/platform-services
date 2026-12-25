package com.workflowplatform.core.selfhealing.api.dev;

import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.core.tool.ToolRegistry;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/dev/tools")
@ConditionalOnProperty(
    prefix = "platform.selfhealing.tool-debug",
    name = "enabled",
    havingValue = "true")
public class ToolDebugController {

  private static final String TOOL_NAME = "get_worker_logs";

  private final ToolRegistry toolRegistry;

  public ToolDebugController(ToolRegistry toolRegistry) {
    this.toolRegistry = toolRegistry;
  }

  @PostMapping("/get-worker-logs")
  public ResponseEntity<ToolDebugResponse> getWorkerLogs(@RequestBody ToolDebugRequest request) {

    // 1. Validate input
    if (request == null || request.jobKey() == null) {
      return error(HttpStatus.BAD_REQUEST, "JOB_KEY_REQUIRED");
    }

    int fromMinutesAgo = request.fromMinutesAgo() == null ? 10 : request.fromMinutesAgo();

    int maxLines = request.maxLines() == null ? 200 : request.maxLines();

    if (fromMinutesAgo < 1 || fromMinutesAgo > 60) {
      return error(HttpStatus.BAD_REQUEST, "INVALID_FROM_MINUTES_AGO");
    }

    if (maxLines < 1 || maxLines > 500) {
      return error(HttpStatus.BAD_REQUEST, "INVALID_MAX_LINES");
    }

    // 2. Resolve tool từ ToolRegistry
    AgentTool tool = toolRegistry.get(TOOL_NAME);

    if (tool == null) {
      return error(HttpStatus.INTERNAL_SERVER_ERROR, "TOOL_NOT_FOUND");
    }

    // 3. Tạo context tối thiểu cho tool
    // get_worker_logs hiện chỉ sử dụng ctx.now().
    AgentTool.ToolContext context =
        new AgentTool.ToolContext(
            null, null, null, new AgentTool.Scope(Set.of()), Instant.now(), 0);

    // 4. Tạo arguments cho tool
    Map<String, Object> args =
        Map.of(
            "jobKey", request.jobKey(),
            "fromMinutesAgo", fromMinutesAgo,
            "maxLines", maxLines);

    // 5. Thực thi trực tiếp, không thông qua LLM
    AgentTool.ToolResult result = toolRegistry.safeExecute(tool, context, args);

    // 6. Trả kết quả
    return ResponseEntity.ok(
        new ToolDebugResponse(TOOL_NAME, result.isOk(), result.data(), result.error()));
  }

  private ResponseEntity<ToolDebugResponse> error(HttpStatus status, String message) {

    return ResponseEntity.status(status)
        .body(new ToolDebugResponse(TOOL_NAME, false, Map.of(), message));
  }

  public record ToolDebugRequest(Long jobKey, Integer fromMinutesAgo, Integer maxLines) {}

  public record ToolDebugResponse(
      String tool, boolean ok, Map<String, Object> data, String error) {}
}
