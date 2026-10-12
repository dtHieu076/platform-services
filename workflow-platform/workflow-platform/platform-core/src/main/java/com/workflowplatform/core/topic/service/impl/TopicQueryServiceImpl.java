package com.workflowplatform.core.topic.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.topic.dto.request.ListTopicsRequest;
import com.workflowplatform.core.topic.dto.request.LookupTopicsRequest;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import com.workflowplatform.core.topic.dto.response.TopicListItemResponse;
import com.workflowplatform.core.topic.dto.response.TopicLookupResponse;
import com.workflowplatform.core.topic.dto.response.TopicPageResponse;
import com.workflowplatform.core.topic.entity.TopicConfigEntity;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.mapper.TopicMapper;
import com.workflowplatform.core.topic.policy.TopicReadScopePolicy;
import com.workflowplatform.core.topic.repository.TopicConfigRepository;
import com.workflowplatform.core.topic.repository.TopicRepository;
import com.workflowplatform.core.topic.repository.specification.TopicSpecification;
import com.workflowplatform.core.topic.service.TopicQueryService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TopicQueryServiceImpl implements TopicQueryService {

  private final TopicRepository topics;
  private final TopicConfigRepository configs;
  private final TopicReadScopePolicy scopePolicy;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public TopicPageResponse list(
      UUID environmentId, ListTopicsRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    PageRequest pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            buildSort(request.safeSortBy(), request.safeSortDir()));

    var spec = TopicSpecification.fromRequest(environmentId, request);
    Page<TopicEntity> page = topics.findAll(spec, pageable);

    List<TopicListItemResponse> items =
        page.getContent().stream()
            .map(
                topic -> {
                  TopicConfigEntity config = configs.findByTopicId(topic.getId()).orElse(null);
                  return TopicMapper.toListItem(topic, config);
                })
            .toList();

    return new TopicPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public TopicDetailResponse detail(UUID environmentId, UUID topicId, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(topicId, "topicId is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    TopicEntity topic =
        topics
            .findByIdAndEnvironmentId(topicId, environmentId)
            .orElseThrow(() -> BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "Topic not found"));

    TopicConfigEntity config = configs.findByTopicId(topicId).orElse(null);

    return TopicMapper.toDetail(topic, config);
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<TopicLookupResponse> lookup(
      UUID environmentId, LookupTopicsRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    int limit = request.safeLimit();
    String keyword = normalize(request.keyword());

    // Build request filter với limit và keyword, status = active (giữ behavior cũ)
    ListTopicsRequest listRequest =
        new ListTopicsRequest(1, limit, keyword, "active", "name", "asc");

    var spec = TopicSpecification.fromRequest(environmentId, listRequest);
    var pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.ASC, "name"));

    return topics.findAll(spec, pageable).getContent().stream().map(TopicMapper::toLookup).toList();
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
    return Sort.by(direction, sortBy);
  }

  private String normalize(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
