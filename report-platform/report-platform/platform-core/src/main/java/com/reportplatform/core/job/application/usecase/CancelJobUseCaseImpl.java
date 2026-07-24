package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.command.CancelJobCommand;
import com.reportplatform.core.job.application.port.in.CancelJobUseCase;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.domain.exception.JobNotFoundException;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;

import java.util.Objects;

public final class CancelJobUseCaseImpl implements CancelJobUseCase {

    private final ReportJobRepository jobRepository;
    private final JobEventPublisher publisher;
    private final QuotaPort quotaPort;

    public CancelJobUseCaseImpl(ReportJobRepository jobRepository, JobEventPublisher publisher,
                                QuotaPort quotaPort) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.publisher = Objects.requireNonNull(publisher);
        this.quotaPort = Objects.requireNonNull(quotaPort);
    }

    @Override
    public JobStatusView execute(CancelJobCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        JobId id = JobId.of(cmd.jobId());
        ReportJob job = jobRepository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
        job.cancel(cmd.reason());
        ReportJob saved = jobRepository.save(job);
        publisher.publishAll(saved.pullDomainEvents());
        quotaPort.release(saved.tenantId().value());
        return JobViewFactory.statusView(saved);
    }
}
