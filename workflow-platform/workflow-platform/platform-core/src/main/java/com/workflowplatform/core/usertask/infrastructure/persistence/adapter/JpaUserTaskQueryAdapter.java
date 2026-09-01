package com.workflowplatform.core.usertask.infrastructure.persistence.adapter;

import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.mapper.UserTaskListItemViewMapper;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;
import com.workflowplatform.core.usertask.infrastructure.persistence.mapper.UserTaskJpaMapper;
import com.workflowplatform.core.usertask.infrastructure.persistence.repository.UserTaskSpringDataRepository;
import com.workflowplatform.core.usertask.infrastructure.persistence.specification.UserTaskJpaSpecification;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class JpaUserTaskQueryAdapter implements UserTaskQueryPort {
    private final UserTaskSpringDataRepository repository;
    private final UserTaskJpaMapper mapper;
    private final UserTaskListItemViewMapper listMapper;
    private final UserTaskDetailViewMapper detailMapper;

    public JpaUserTaskQueryAdapter(UserTaskSpringDataRepository repository, UserTaskJpaMapper mapper,
        UserTaskListItemViewMapper listMapper, UserTaskDetailViewMapper detailMapper) {
        this.repository = repository;
        this.mapper = mapper;
        this.listMapper = listMapper;
        this.detailMapper = detailMapper;
    }

    @Override
    public UserTaskPageView list(UUID environmentId, ListUserTasksQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
        var page = repository.findAll(UserTaskJpaSpecification.list(environmentId, query),
            PageRequest.of(safePage(query.page()) - 1, safeSize(query.pageSize()), sort(query.sortBy(), query.sortDir())));
        var items = page.getContent().stream().map(mapper::toDomain).map(listMapper::toListItem).toList();
        return new UserTaskPageView(items, page.getTotalElements(), safePage(query.page()), safeSize(query.pageSize()));
    }

    @Override
    public Optional<UserTaskDetailView> getById(UUID environmentId, GetUserTaskByIdQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
        return repository.findByIdAndEnvironmentId(query.userTaskId(), environmentId).map(mapper::toDomain).map(detailMapper::toDetail);
    }

    @Override
    public List<UserTaskLookupView> lookup(UUID environmentId, LookupUserTasksQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
        var limit = query.limit() <= 0 ? 20 : Math.min(query.limit(), 50);
        return repository.findAll(UserTaskJpaSpecification.lookup(environmentId, query), PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(mapper::toDomain)
            .map(listMapper::toLookup)
            .toList();
    }

    private int safePage(int page) {
        return Math.max(1, page);
    }

    private int safeSize(int size) {
        return size <= 0 ? 20 : Math.min(size, 100);
    }

    private Sort sort(String sortBy, String sortDir) {
        var property = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
        var direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }
}
