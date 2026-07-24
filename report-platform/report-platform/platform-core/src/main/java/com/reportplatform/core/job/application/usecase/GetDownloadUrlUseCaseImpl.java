package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.in.GetDownloadUrlUseCase;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.query.GetDownloadUrlQuery;
import com.reportplatform.core.job.application.view.DownloadUrlView;
import com.reportplatform.core.job.domain.exception.ResultNotFoundException;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportResult;

import java.time.Duration;
import java.util.Objects;

public final class GetDownloadUrlUseCaseImpl implements GetDownloadUrlUseCase {

    private final ReportResultRepository resultRepository;
    private final DownloadUrlPort downloadUrlPort;
    private final RenderTimeoutProvider timeoutProvider;

    public GetDownloadUrlUseCaseImpl(ReportResultRepository resultRepository,
                                     DownloadUrlPort downloadUrlPort,
                                     RenderTimeoutProvider timeoutProvider) {
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.downloadUrlPort = Objects.requireNonNull(downloadUrlPort);
        this.timeoutProvider = Objects.requireNonNull(timeoutProvider);
    }

    @Override
    public DownloadUrlView execute(GetDownloadUrlQuery q) {
        Objects.requireNonNull(q, "query");
        JobId jobId = JobId.of(q.jobId());
        ReportResult result = resultRepository.findByJobId(jobId)
                .orElseThrow(() -> new ResultNotFoundException(jobId));
        DownloadUrlPort.PresignedUrl url = downloadUrlPort.presign(
                result.storageRef().storageKey(),
                Duration.ofSeconds(timeoutProvider.downloadUrlTtlSeconds()));
        return new DownloadUrlView(
                jobId.value(),
                url.url(),
                result.storageRef().contentType(),
                result.storageRef().sizeBytes(),
                url.expiresAt()
        );
    }
}
