package com.workflowplatform.core.backgroundjob.infrastructure.worker;

import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.application.result.ClaimedBackgroundJob;
import com.workflowplatform.core.backgroundjob.application.port.out.ReportExportExecutorPort;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.Optional;

public final class ReportExportWorker implements BackgroundJobWorker {
    private final BackgroundJobLifecycleUseCase lifecycle;
    private final ReportExportExecutorPort executor;
    public ReportExportWorker(BackgroundJobLifecycleUseCase lifecycle, ReportExportExecutorPort executor) { this.lifecycle = lifecycle; this.executor = executor; }
    @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
    public void poll() {
        Optional<ClaimedBackgroundJob> claimed = lifecycle.claimNext(BackgroundJobType.REPORT_EXPORT);
        claimed.ifPresent(job -> executor.execute(job.id(), job.payload()));
    }
}
