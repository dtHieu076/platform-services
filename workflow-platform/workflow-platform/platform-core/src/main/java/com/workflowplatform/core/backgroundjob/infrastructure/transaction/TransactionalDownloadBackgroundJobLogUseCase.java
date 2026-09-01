package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.DownloadBackgroundJobLogUseCase;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

public final class TransactionalDownloadBackgroundJobLogUseCase implements DownloadBackgroundJobLogUseCase {
    private final DownloadBackgroundJobLogUseCase delegate;
    public TransactionalDownloadBackgroundJobLogUseCase(DownloadBackgroundJobLogUseCase delegate) { this.delegate = delegate; }
    @Transactional(readOnly = true)
    public void writeCsv(UUID jobId, OutputStream outputStream) throws IOException { delegate.writeCsv(jobId, outputStream); }
}
