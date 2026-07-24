package com.workflowplatform.core.topic;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.topic.dto.TopicResponse;
import com.workflowplatform.core.topic.dto.UpdateTopicConfigRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for Topic (Zeebe Job Type) management.
 * Covers UC-30 (retry policy), UC-31 (timeout policy) and the topic listing endpoint.
 */
@RestController
@RequestMapping("/api/v1/topics")
@RequiredArgsConstructor
@Tag(name = "Topic", description = "APIs for managing Job Type (topic) registry and retry/timeout configuration")
public class TopicController {

    private final TopicService topicService;

    @Operation(summary = "List topics", description = "List Job Types auto-discovered from deployed BPMN files, used to pick topics on UC-30/31/35 screens")
    @GetMapping
    public ResponseEntity<PageResponse<TopicResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID ownerTeamId) {
        PageResponse<TopicResponse> response = topicService.list(environment, page, pageSize, search, ownerTeamId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update topic retry/timeout config", description = "UC-30 / UC-31: configure retry policy and job lock timeout for a topic")
    @PutMapping("/{id}/config")
    public ResponseEntity<ApiResponse<TopicResponse>> updateConfig(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTopicConfigRequest request) {
        TopicResponse response = topicService.updateConfig(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
