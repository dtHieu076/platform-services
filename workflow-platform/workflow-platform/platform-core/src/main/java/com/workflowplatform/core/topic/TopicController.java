package com.workflowplatform.core.topic;

import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import com.workflowplatform.core.topic.dto.request.ListTopicsRequest;
import com.workflowplatform.core.topic.dto.request.LookupTopicsRequest;
import com.workflowplatform.core.topic.dto.request.UpdateTopicConfigRequest;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import com.workflowplatform.core.topic.dto.response.TopicListItemResponse;
import com.workflowplatform.core.topic.dto.response.TopicLookupResponse;
import com.workflowplatform.core.topic.dto.response.TopicPageResponse;
import com.workflowplatform.core.topic.service.TopicCommandService;
import com.workflowplatform.core.topic.service.TopicQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class TopicController {

  private final TopicQueryService queryService;
  private final TopicCommandService commandService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // LIST
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<TopicListItemResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "name") String sortBy,
      @RequestParam(defaultValue = "asc") String sortDir) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ListTopicsRequest request =
        new ListTopicsRequest(page, pageSize, keyword, status, sortBy, sortDir);

    TopicPageResponse result = queryService.list(environmentId, request, actor);

    return ResponseEntity.ok(
        PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
  }

  // ============================================================
  // LOOKUP
  // ============================================================

  @GetMapping("/lookup")
  public ResponseEntity<List<TopicLookupResponse>> lookup(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "20") int limit) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(
        queryService.lookup(environmentId, new LookupTopicsRequest(keyword, limit), actor));
  }

  // ============================================================
  // DETAIL
  // ============================================================

  @GetMapping("/{id}")
  public ResponseEntity<TopicDetailResponse> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(queryService.detail(environmentId, id, actor));
  }

  // ============================================================
  // UPDATE CONFIG
  // ============================================================

  @PatchMapping("/{id}/config")
  public ResponseEntity<TopicDetailResponse> updateConfig(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateTopicConfigRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(commandService.updateConfig(environmentId, id, request, actor));
  }
}
