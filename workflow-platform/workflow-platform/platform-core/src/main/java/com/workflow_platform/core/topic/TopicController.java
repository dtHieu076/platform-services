package com.workflow_platform.core.topic;

import com.workflow_platform.core.common.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/topics")
public class TopicController {
    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Object>>> listTopics(@RequestParam Map<String, Object> params) {
        return ResponseEntity.ok(new ApiResponse<>(true, topicService.listTopics(params), "Topics fetched successfully"));
    }

    @PutMapping("/{id}/config")
    public ResponseEntity<ApiResponse<Object>> updateTopicConfig(@PathVariable UUID id, @RequestBody Map<String, Object> request) {
        return ResponseEntity.ok(new ApiResponse<>(true, topicService.updateTopicConfig(id, request), "Topic config updated"));
    }
}
