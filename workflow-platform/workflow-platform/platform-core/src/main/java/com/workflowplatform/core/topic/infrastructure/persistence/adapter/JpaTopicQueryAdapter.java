package com.workflowplatform.core.topic.infrastructure.persistence.adapter;

import com.workflowplatform.core.topic.application.mapper.TopicViewMapper;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import com.workflowplatform.core.topic.application.view.TopicPageView;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicConfigJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicConfigSpringDataRepository;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicSpringDataRepository;
import com.workflowplatform.core.topic.infrastructure.persistence.specification.TopicJpaSpecification;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaTopicQueryAdapter implements TopicQueryPort {
  private final TopicSpringDataRepository topics;
  private final TopicConfigSpringDataRepository configs;
  private final TopicJpaMapper topicMapper;
  private final TopicConfigJpaMapper configMapper;
  private final TopicViewMapper viewMapper;

  @Override
  public TopicPageView list(
      UUID environmentId, ListTopicsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    var page =
        topics.findAll(
            TopicJpaSpecification.list(environmentId, query),
            PageRequest.of(
                safePage(query.page()) - 1,
                safeSize(query.pageSize()),
                sort(query.sortBy(), query.sortDir())));
    var items =
        page.getContent().stream()
            .map(
                topic ->
                    topicMapper.toDomain(
                        topic,
                        configs
                            .findByTopicId(topic.getId())
                            .map(configMapper::toDomain)
                            .orElse(null)))
            .map(viewMapper::toListItem)
            .toList();
    return new TopicPageView(
        items, page.getTotalElements(), safePage(query.page()), safeSize(query.pageSize()));
  }

  @Override
  public Optional<TopicDetailView> getById(
      UUID environmentId, GetTopicByIdQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    return topics
        .findByIdAndEnvironmentId(query.topicId(), environmentId)
        .map(
            topic ->
                topicMapper.toDomain(
                    topic,
                    configs.findByTopicId(topic.getId()).map(configMapper::toDomain).orElse(null)))
        .map(viewMapper::toDetail);
  }

  @Override
  public List<TopicLookupView> lookup(
      UUID environmentId, LookupTopicsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
    var listQuery =
        new ListTopicsQuery(
            query.environment(),
            1,
            query.limit() <= 0 ? 20 : Math.min(query.limit(), 50),
            query.keyword(),
            "active",
            "name",
            "asc");
    return topics
        .findAll(
            TopicJpaSpecification.list(environmentId, listQuery),
            PageRequest.of(0, listQuery.pageSize(), Sort.by(Sort.Direction.ASC, "name")))
        .stream()
        .map(
            topic ->
                topicMapper.toDomain(
                    topic,
                    configs.findByTopicId(topic.getId()).map(configMapper::toDomain).orElse(null)))
        .map(viewMapper::toLookup)
        .toList();
  }

  private int safePage(int page) {
    return Math.max(1, page);
  }

  private int safeSize(int size) {
    return size <= 0 ? 20 : Math.min(size, 100);
  }

  private Sort sort(String sortBy, String sortDir) {
    var property = sortBy == null || sortBy.isBlank() ? "name" : sortBy;
    var direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
    return Sort.by(direction, property);
  }
}
