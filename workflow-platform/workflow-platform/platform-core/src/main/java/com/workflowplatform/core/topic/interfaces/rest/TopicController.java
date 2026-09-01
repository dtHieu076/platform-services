package com.workflowplatform.core.topic.interfaces.rest;

import com.workflowplatform.core.topic.application.port.in.GetTopicByIdUseCase;
import com.workflowplatform.core.topic.application.port.in.ListTopicsUseCase;
import com.workflowplatform.core.topic.application.port.in.LookupTopicsUseCase;
import com.workflowplatform.core.topic.application.port.in.UpdateTopicConfigUseCase;
import com.workflowplatform.core.topic.interfaces.rest.mapper.TopicRestMapper;
import com.workflowplatform.core.topic.interfaces.rest.request.ListTopicsRequest;
import com.workflowplatform.core.topic.interfaces.rest.request.UpdateTopicConfigRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/topics")
public class TopicController {
    private final ListTopicsUseCase listTopics;
    private final GetTopicByIdUseCase getTopicById;
    private final LookupTopicsUseCase lookupTopics;
    private final UpdateTopicConfigUseCase updateTopicConfig;
    private final TopicRestMapper mapper;

    public TopicController(ListTopicsUseCase listTopics, GetTopicByIdUseCase getTopicById, LookupTopicsUseCase lookupTopics, UpdateTopicConfigUseCase updateTopicConfig, TopicRestMapper mapper) {
        this.listTopics = listTopics;
        this.getTopicById = getTopicById;
        this.lookupTopics = lookupTopics;
        this.updateTopicConfig = updateTopicConfig;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestHeader("X-Environment") String environment,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir) {
        var request = new ListTopicsRequest(page, pageSize, keyword, status, sortBy, sortDir);
        return ResponseEntity.ok(mapper.toResponse(listTopics.execute(mapper.toQuery(environment, request))));
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(@RequestHeader("X-Environment") String environment,
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(lookupTopics.execute(mapper.toLookupQuery(environment, keyword, limit)).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(getTopicById.execute(mapper.toQuery(environment, id))));
    }

    @PatchMapping("/{id}/config")
    public ResponseEntity<?> updateConfig(@RequestHeader("X-Environment") String environment, @PathVariable UUID id, @RequestBody UpdateTopicConfigRequest request) {
        return ResponseEntity.ok(mapper.toResponse(updateTopicConfig.execute(mapper.toCommand(environment, id, request))));
    }
}
