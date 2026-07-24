package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.command.RetryJobCommand;
import com.reportplatform.core.job.application.port.in.RetryJobUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.domain.exception.JobNotFoundException;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;

import java.util.Objects;

/**
 * Retry 1 job FAILED. Aggregate ghi RetryAttempt + chuyển RESOLVING_DATA.
 * Sau đó re-dispatch:
 *  - ASYNC → dispatch Kafka lại (ProcessJob sẽ chạy).
 *  - SYNC  → không tự chạy pipeline ở đây (retry SYNC hiếm); trả status để client
 *            gọi lại submit hoặc admin theo dõi. MVP: dispatch async luôn cho đơn giản.
 */
public final class RetryJobUseCaseImpl implements RetryJobUseCase {

    private final ReportJobRepository jobRepository;
    private final JobEventPublisher publisher;
    private final AsyncDispatcherPort asyncDispatcher;

    public RetryJobUseCaseImpl(ReportJobRepository jobRepository, JobEventPublisher publisher,
                               AsyncDispatcherPort asyncDispatcher) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.publisher = Objects.requireNonNull(publisher);
        this.asyncDispatcher = Objects.requireNonNull(asyncDispatcher);
    }

    @Override
    public JobStatusView execute(RetryJobCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        JobId id = JobId.of(cmd.jobId());
        ReportJob job = jobRepository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
        job.retry();                       // aggregate: ghi attempt + RESOLVING_DATA (throw nếu hết lượt)
        ReportJob saved = jobRepository.save(job);
        publisher.publishAll(saved.pullDomainEvents());

        // Re-dispatch async để ProcessJob chạy lại pipeline.
        // (Kể cả job gốc SYNC — retry đưa về async để không block caller.)
        asyncDispatcher.dispatch(saved.id());
        return JobViewFactory.statusView(saved);
    }

    @SuppressWarnings("unused")
    private static JobChannel ref() { return JobChannel.ASYNC; }
}
