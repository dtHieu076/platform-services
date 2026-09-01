package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.command.UpdateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.mapper.TeamViewMapper;
import com.workflowplatform.core.identityaccess.team.application.port.in.UpdateTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.*;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.domain.policy.TeamUpdatePolicy;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class UpdateTeamHandler implements UpdateTeamUseCase {

    private final TeamRepositoryPort teams;
    private final TeamOwnershipGuardPort ownership;
    private final TeamAuditPort audit;
    private final CurrentActorPort actor;
    private final TeamUpdatePolicy policy;
    private final TeamViewMapper mapper;
    private final Clock clock;

    public UpdateTeamHandler(
            TeamRepositoryPort teams,
            TeamOwnershipGuardPort ownership,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamUpdatePolicy policy,
            TeamViewMapper mapper,
            Clock clock) {
        this.teams = Objects.requireNonNull(teams, "teams");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.actor = Objects.requireNonNull(actor, "actor");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public TeamDetailView execute(UpdateTeamCommand command) {
        Objects.requireNonNull(command, "command");

        // 1. Tải Aggregate từ CSDL
        Team existing = teams.findById(command.teamId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED,
                        "Team không tồn tại trên hệ thống."
                ));

        // 2. Kiểm tra trạng thái xóa mềm
        policy.validate(existing.deleted());

        // 3. Kiểm tra No-op update (BR-UR09-11 / E7): Nếu dữ liệu không thay đổi -> trả về hiện tại, không ghi DB, không ghi audit
        String currentDesc = existing.description() == null ? "" : existing.description().value();
        String newDesc = command.description() == null ? "" : command.description().trim();
        String currentDisplayName = existing.displayName().value();
        String newDisplayName = command.displayName() == null ? "" : command.displayName().replaceAll("\\s+", " ").trim();

        if (currentDisplayName.equals(newDisplayName) && currentDesc.equals(newDesc)) {
            return mapper.toDetail(existing, ownership.summarize(existing.id().value()));
        }

        // 4. Lưu snapshot beforeState
        Map<String, Object> beforeState = new HashMap<>();
        beforeState.put("displayName", existing.displayName().value());
        beforeState.put("description", currentDesc);

        Instant now = clock.instant();

        // 5. Cập nhật Aggregate Bất biến
        Team updated = existing.update(newDisplayName, newDesc, now);
        Team saved = teams.save(updated);

        // 6. Lưu snapshot afterState và ghi Audit Log
        Map<String, Object> afterState = new HashMap<>();
        afterState.put("displayName", saved.displayName().value());
        afterState.put("description", newDesc);

        UUID actorId = actor.currentActorId();
        audit.teamUpdated(actorId, saved.id().value(), saved.displayName().value(), beforeState, afterState);

        return mapper.toDetail(saved, ownership.summarize(saved.id().value()));
    }
}
