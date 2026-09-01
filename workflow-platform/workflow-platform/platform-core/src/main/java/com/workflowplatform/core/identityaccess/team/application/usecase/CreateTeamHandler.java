package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.command.CreateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.mapper.TeamViewMapper;
import com.workflowplatform.core.identityaccess.team.application.port.in.CreateTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.*;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamCreationPolicy;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamSlugPolicy;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class CreateTeamHandler implements CreateTeamUseCase {

    private final TeamRepositoryPort teams;
    private final TeamAuditPort audit;
    private final CurrentActorPort actor;
    private final TeamSlugPolicy slugPolicy;
    private final TeamCreationPolicy creationPolicy;
    private final TeamViewMapper mapper;
    private final Clock clock;

    public CreateTeamHandler(
            TeamRepositoryPort teams,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamSlugPolicy slugPolicy,
            TeamCreationPolicy creationPolicy,
            TeamViewMapper mapper,
            Clock clock) {
        this.teams = Objects.requireNonNull(teams, "teams");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.actor = Objects.requireNonNull(actor, "actor");
        this.slugPolicy = Objects.requireNonNull(slugPolicy, "slugPolicy");
        this.creationPolicy = Objects.requireNonNull(creationPolicy, "creationPolicy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public TeamDetailView execute(CreateTeamCommand command) {
        Objects.requireNonNull(command, "command");
        Instant now = clock.instant();

        // 1. Xác định và chuẩn hóa Slug (nếu chưa có thì sinh tự động từ DisplayName)
        String rawSlug = (command.name() == null || command.name().isBlank())
                ? slugPolicy.slugify(command.displayName())
                : command.name().trim();

        // 2. Kiểm tra tính duy nhất của Slug (BR-UR09-03)
        creationPolicy.validate(teams.existsByName(rawSlug));

        // 3. Khởi tạo Aggregate Root
        Team newTeam = Team.createNew(
                rawSlug,
                command.displayName(),
                command.description(),
                now
        );

        // 4. Lưu vào CSDL
        Team saved = teams.save(newTeam);
        UUID actorId = actor.currentActorId();

        // 5. Ghi Audit Log team.create (BR-UR09-10)
        audit.teamCreated(
                actorId,
                saved.id().value(),
                saved.name().value(),
                saved.displayName().value(),
                Map.of(
                        "slug", saved.name().value(),
                        "displayName", saved.displayName().value(),
                        "description", saved.description() == null ? "" : saved.description().value()
                )
        );

        return mapper.toDetail(saved, new TeamOwnershipSummaryView(saved.id().value(), 0, 0, 0, false));
    }
}
