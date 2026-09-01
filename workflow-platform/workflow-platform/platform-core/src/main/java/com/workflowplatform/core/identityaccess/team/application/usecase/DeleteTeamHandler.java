package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.command.DeleteTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.port.in.DeleteTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.*;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamDeletePolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.CachePort;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class DeleteTeamHandler implements DeleteTeamUseCase {

    private final TeamRepositoryPort teams;
    private final TeamOwnershipGuardPort ownership;
    private final TeamAuditPort audit;
    private final CurrentActorPort actor;
    private final TeamDeletePolicy policy;
    private final CachePort cachePort;
    private final Clock clock;

    public DeleteTeamHandler(
            TeamRepositoryPort teams,
            TeamOwnershipGuardPort ownership,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamDeletePolicy policy,
            CachePort cachePort,
            Clock clock) {
        this.teams = Objects.requireNonNull(teams, "teams");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.actor = Objects.requireNonNull(actor, "actor");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.cachePort = Objects.requireNonNull(cachePort, "cachePort");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Void execute(DeleteTeamCommand command) {
        Objects.requireNonNull(command, "command");

        // 1. Tải Aggregate từ CSDL
        Team team = teams.findById(command.teamId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED,
                        "Team không tồn tại hoặc đã bị xóa mềm trước đó."
                ));

        if (team.deleted()) {
            throw new BusinessException(
                    ErrorCode.TEAM_ALREADY_DELETED,
                    "Team đã kết thúc vòng đời."
            );
        }

        // 2. Xác thực xác nhận nâng cao theo chuẩn BR-003 / BR-UR09-09
        policy.validateHighRiskConfirmation(
                command.reason(),
                command.confirmRisk(),
                command.slugConfirmation(),
                team.name().value()
        );

        // 3. Đối soát Orphan Guard (BR-UR09-06): Process Definition, Service, Topic
        TeamOwnershipSummaryView summary = ownership.summarize(command.teamId());
        policy.validateOrphanGuard(
                summary.processCount() > 0,
                summary.serviceCount() > 0,
                summary.topicCount() > 0
        );

        Instant now = clock.instant();

        // 4. Cập nhật trạng thái Aggregate thành Deleted
        Team deletedTeam = team.delete(now);
        teams.save(deletedTeam);

        // 5. Tức thời vô hiệu hóa quyền Team Scope bằng cách làm sạch Cache (BR-UR09-08)
        cachePort.evict("team-scope:" + command.teamId().toString());

        // 6. Ghi nhận Audit Log team.delete (BR-UR09-10)
        UUID actorId = actor.currentActorId();
        audit.teamDeleted(actorId, command.teamId(), team.name().value(), command.reason());

        return null;
    }
}
