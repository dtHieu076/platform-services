package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.query.GetTeamByIdQuery;
import com.workflowplatform.core.identityaccess.team.application.query.ListTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.query.LookupTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamLookupView;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.entity.TeamJpaEntity;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository.TeamSpringDataRepository;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.workflowplatform.core.identityaccess.team.application.query.TeamSortDirection;
import com.workflowplatform.core.identityaccess.team.application.query.TeamSortField;
import com.workflowplatform.core.identityaccess.team.application.view.TeamFilterView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListItemView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamPaginationView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamSortView;

public final class JpaTeamQueryRepositoryAdapter implements TeamQueryRepositoryPort {

    private final TeamSpringDataRepository teams;
    private final TeamOwnershipGuardPort ownership;

    public JpaTeamQueryRepositoryAdapter(TeamSpringDataRepository teams, TeamOwnershipGuardPort ownership) {
        this.teams = Objects.requireNonNull(teams, "teams");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
    }

    @Override
    public TeamDetailView getDetail(GetTeamByIdQuery q) {
        TeamJpaEntity e = teams.findById(q.teamId())
                .orElseThrow(() -> new BusinessException(ErrorCode.TEAM_NOT_FOUND_OR_DELETED, "Không tìm thấy hồ sơ Team yêu cầu."));

        return new TeamDetailView(e.getId(), e.getName(), e.getDisplayName(), e.getDescription(), ownership.summarize(e.getId()),
                e.getDeletedAt() != null, e.getCreatedAt(), e.getUpdatedAt());
    }

    @Override
    public TeamListView list(ListTeamsQuery query) {
        Objects.requireNonNull(query, "query");

        Sort sort = createSort(query.sortBy(), query.sortDir());

        PageRequest pageRequest = PageRequest.of(query.page() - 1, query.pageSize(), sort);

        String search = query.search() == null ? "" : query.search().trim();

        Page<TeamJpaEntity> pageResult = teams.listTeams(search, query.status().value(), pageRequest);

        List<TeamListItemView> items = pageResult.getContent().stream().map(this::toListItemView).toList();

        TeamPaginationView pagination = new TeamPaginationView(pageResult.getNumber() + 1, pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages(), pageResult.hasPrevious(), pageResult.hasNext());

        TeamSortView sortView = new TeamSortView(query.sortBy().value(), query.sortDir().value());

        TeamFilterView filterView = new TeamFilterView(query.search(), query.status().value());

        return new TeamListView(items, pagination, sortView, filterView);
    }

    @Override
    public List<TeamLookupView> lookup(LookupTeamsQuery q) {
        int limit = Math.max(1, Math.min(q.limit(), 50));
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.ASC, "displayName"));

        Page<TeamJpaEntity> pageResult = teams.searchTeams(q.search() == null || q.search().isBlank() ? null : q.search().trim(), false,
                pageRequest);

        return pageResult.getContent().stream().map(e -> new TeamLookupView(e.getId(), e.getName(), e.getDisplayName())).toList();
    }

    private TeamListItemView toListItemView(TeamJpaEntity entity) {
        String status = entity.getDeletedAt() == null ? "active" : "deleted";

        return new TeamListItemView(entity.getId(), entity.getName(), entity.getDisplayName(), entity.getDescription(), status,
                entity.getCreatedAt(), entity.getUpdatedAt(), entity.getDeletedAt());
    }

    private Sort createSort(TeamSortField sortField, TeamSortDirection sortDirection) {
        String property = switch (sortField) {
            case NAME -> "name";
            case DISPLAY_NAME -> "displayName";
            case CREATED_AT -> "createdAt";
            case UPDATED_AT -> "updatedAt";
        };

        Sort.Direction direction = sortDirection == TeamSortDirection.ASC ? Sort.Direction.ASC : Sort.Direction.DESC;

        return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
    }
}
