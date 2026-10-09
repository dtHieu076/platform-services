package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.application.port.in.CancelBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobRepositoryPort;
import com.workflowplatform.core.backgroundjob.application.port.out.CurrentActorEmailPort;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJob;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.shared.domain.model.DomainResult;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CancelBackgroundJobHandler implements CancelBackgroundJobUseCase {

  private final BackgroundJobRepositoryPort repository;
  private final CurrentActorEmailPort actor;
  private final AuditLogWriter audit;
  private final ClockPort clock;

  @Override
  public void cancel(UUID id) {
    BackgroundJob job =
        repository
            .findById(id)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.VALIDATION_ERROR, "Không tìm thấy tác vụ chạy nền"));

    String email = actor.requireEmail();

    try {
      DomainResult<BackgroundJob> domainResult = job.cancel(clock.now());
      job = domainResult.state();
    } catch (IllegalStateException e) {
      throw BusinessException.of(
          ErrorCode.INSTANCE_ALREADY_ENDED,
          "Chỉ có thể hủy tác vụ khi ở trạng thái Xếp hàng (queued)");
    }

    repository.save(job);

    audit.write(
        AppendAuditLogCommand.forCurrentActorAction(
            null,
            "config.restore_cancel",
            "background_job",
            id.toString(),
            job.type().value(),
            null,
            Map.of("status", "cancelled"),
            "Manual cancel triggered by user: " + email));
  }
}
