package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.query.GetTeamByIdQuery;
import com.workflowplatform.core.identityaccess.team.application.query.ListTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.query.LookupTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamLookupView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamPageView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamView;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.entity.TeamJpaEntity;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository.TeamSpringDataRepository;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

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
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED,
                        "Không tìm thấy hồ sơ Team yêu cầu."
                ));

        return new TeamDetailView(
                e.getId(),
                e.getName(),
                e.getDisplayName(),
                e.getDescription(),
                ownership.summarize(e.getId()),
                e.getDeletedAt() != null,
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    @Override
    public TeamPageView list(ListTeamsQuery q) {
        int pageIndex = Math.max(0, q.page() - 1);
        int pageSize = q.pageSize() <= 0 ? 20 : Math.min(q.pageSize(), 100);

        Sort.Direction direction = "ASC".equalsIgnoreCase(q.sortDirection()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortProperty = "name".equalsIgnoreCase(q.sortBy()) ? "name" :
                              "displayName".equalsIgnoreCase(q.sortBy()) ? "displayName" : "createdAt";

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, Sort.by(direction, sortProperty));

        Page<TeamJpaEntity> pageResult = teams.searchTeams(
                q.search() == null || q.search().isBlank() ? null : q.search().trim(),
                Boolean.TRUE.equals(q.includeDeleted()),
                pageRequest
        );

        List<TeamView> items = pageResult.getContent().stream()
                .map(e -> new TeamView(
                        e.getId(),
                        e.getName(),
                        e.getDisplayName(),
                        e.getDescription(),
                        e.getDeletedAt() != null,
                        e.getCreatedAt(),
                        e.getUpdatedAt()
                ))
                .toList();

        return new TeamPageView(items, pageResult.getTotalElements(), q.page(), pageSize);
    }

    @Override
    public List<TeamLookupView> lookup(LookupTeamsQuery q) {
        int limit = Math.max(1, Math.min(q.limit(), 50));
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.ASC, "displayName"));

        Page<TeamJpaEntity> pageResult = teams.searchTeams(
                q.search() == null || q.search().isBlank() ? null : q.search().trim(),
                false,
                pageRequest
        );

        return pageResult.getContent().stream()
                .map(e -> new TeamLookupView(e.getId(), e.getName(), e.getDisplayName()))
                .toList();
    }
}
