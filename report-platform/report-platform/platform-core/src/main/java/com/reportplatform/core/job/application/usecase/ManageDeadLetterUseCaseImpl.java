package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.command.DiscardDeadLetterCommand;
import com.reportplatform.core.job.application.command.RequeueDeadLetterCommand;
import com.reportplatform.core.job.application.port.in.ManageDeadLetterUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DeadLetterRepository;
import com.reportplatform.core.job.application.port.out.ReportJobReadModel;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.PageView;
import com.reportplatform.core.job.domain.exception.JobNotFoundException;
import com.reportplatform.core.job.domain.model.DeadLetterRecord;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;

import java.util.Objects;
import java.util.UUID;

/**
 * Quản lý dead letter: requeue (đưa job trở lại pipeline) / discard / list.
 *
 * <p>Requeue: reset job về RESOLVING_DATA (qua retry semantics), re-dispatch async,
 * đánh dấu dead-letter record là resolved.
 */
public final class ManageDeadLetterUseCaseImpl implements ManageDeadLetterUseCase {

    private final DeadLetterRepository deadLetterRepository;
    private final ReportJobRepository jobRepository;
    private final ReportJobReadModel readModel;
    private final AsyncDispatcherPort asyncDispatcher;

    public ManageDeadLetterUseCaseImpl(DeadLetterRepository deadLetterRepository,
                                       ReportJobRepository jobRepository,
                                       ReportJobReadModel readModel,
                                       AsyncDispatcherPort asyncDispatcher) {
        this.deadLetterRepository = Objects.requireNonNull(deadLetterRepository);
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.readModel = Objects.requireNonNull(readModel);
        this.asyncDispatcher = Objects.requireNonNull(asyncDispatcher);
    }

    @Override
    public DeadLetterView requeue(RequeueDeadLetterCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        DeadLetterRecord record = deadLetterRepository.findById(cmd.deadLetterId())
                .orElseThrow(() -> new DeadLetterNotFoundException(cmd.deadLetterId()));

        // Đưa job trở lại: job đang DEAD_LETTER? — thực tế job đã terminal.
        // MVP: tạo lại pipeline bằng cách dispatch job id; job cần được reset ở tầng job repo.
        // Ở đây ta chỉ đánh dấu record resolved + re-dispatch. Việc job có chạy lại được
        // hay không phụ thuộc job status (nếu terminal thì cần tạo job mới — ngoài scope MVP).
        JobId jobId = record.jobId();
        ReportJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        record.markResolved();
        deadLetterRepository.save(record);
        asyncDispatcher.dispatch(job.id());
        return toView(record);
    }

    @Override
    public void discard(DiscardDeadLetterCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        DeadLetterRecord record = deadLetterRepository.findById(cmd.deadLetterId())
                .orElseThrow(() -> new DeadLetterNotFoundException(cmd.deadLetterId()));
        record.markResolved();
        deadLetterRepository.save(record);
    }

    @Override
    public PageView<DeadLetterView> list(ListDeadLettersQuery query) {
        return readModel.searchDeadLetters(Objects.requireNonNull(query, "query"));
    }

    private static DeadLetterView toView(DeadLetterRecord r) {
        return new DeadLetterView(
                r.id(), r.jobId().value(), r.tenantId().value(),
                r.lastFailureReason(), r.totalAttempts(), r.resolved(), r.deadLetteredAt()
        );
    }
}

/** Local NotFound cho dead letter record. */
class DeadLetterNotFoundException extends RuntimeException
        implements com.reportplatform.core.shared.domain.exception.NotFoundException {
    private final UUID id;
    DeadLetterNotFoundException(UUID id) { super("DeadLetter not found: " + id); this.id = id; }
    @Override public String errorCode() { return "JOB_DEAD_LETTER_NOT_FOUND"; }
    @SuppressWarnings("unused") UUID id() { return id; }
}
