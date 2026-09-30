package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.command.CreateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.mapper.TeamViewMapper;
import com.workflowplatform.core.identityaccess.team.application.port.in.CreateTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.CurrentActorPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamAuditPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamCreationPolicy;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamSlugPolicy;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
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

    public CreateTeamHandler(TeamRepositoryPort teams, TeamAuditPort audit, CurrentActorPort actor, TeamSlugPolicy slugPolicy,
            TeamCreationPolicy creationPolicy, TeamViewMapper mapper, Clock clock) {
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

        String rawSlug = command.name() == null || command.name().isBlank() ? slugPolicy.slugify(command.displayName())
                : command.name().trim();

        creationPolicy.validate(teams.existsByName(rawSlug));

        Team newTeam = Team.createNew(rawSlug, command.displayName(), command.description(), now);

        Team saved = teams.save(newTeam);

        UUID actorId = actor.currentActorId();

        Map<String, Object> afterState = new LinkedHashMap<>();

        afterState.put("slug", saved.name().value());

        afterState.put("displayName", saved.displayName().value());

        afterState.put("description", saved.description() == null ? null : saved.description().value());

        audit.teamCreated(actorId, saved.id().value(), saved.name().value(), saved.displayName().value(), afterState);

        return mapper.toDetail(saved, new TeamOwnershipSummaryView(saved.id().value(), 0, 0, 0, false));
    }
}