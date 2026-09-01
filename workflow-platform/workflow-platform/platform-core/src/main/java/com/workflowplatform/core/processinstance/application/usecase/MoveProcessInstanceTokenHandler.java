package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.MoveProcessInstanceTokenCommand;
import com.workflowplatform.core.processinstance.application.port.in.MoveProcessInstanceTokenUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.MoveTokenView;
import com.workflowplatform.core.processinstance.domain.policy.TokenMovePolicy;
import java.time.Clock;

public final class MoveProcessInstanceTokenHandler implements MoveProcessInstanceTokenUseCase {
 private final ProcessInstanceRepositoryPort repo; private final ZeebeProcessInstanceModificationPort zeebe; private final AuditLogPort audit; private final TokenMovePolicy policy; private final Clock clock;
 public MoveProcessInstanceTokenHandler(ProcessInstanceRepositoryPort repo, ZeebeProcessInstanceModificationPort zeebe, AuditLogPort audit, TokenMovePolicy policy, Clock clock) { this.repo=repo; this.zeebe=zeebe; this.audit=audit; this.policy=policy; this.clock=clock; }
 public MoveTokenView execute(MoveProcessInstanceTokenCommand input) { var instance=repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow(); policy.validate(instance.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason()); zeebe.moveToken(instance.zeebeProcessInstanceKey().value(), input.fromElementInstanceKey(), input.toElementId(), Boolean.TRUE.equals(input.cancelCurrentToken())); audit.record("instance.token_move", instance.id().value(), input.reason(), input.actorId()); return new MoveTokenView(input.fromElementInstanceKey(), input.fromElementId(), input.toElementId(), clock.instant()); }
}
