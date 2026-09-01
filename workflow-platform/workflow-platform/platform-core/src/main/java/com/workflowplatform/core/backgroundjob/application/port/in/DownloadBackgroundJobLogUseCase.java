package com.workflowplatform.core.backgroundjob.application.port.in;

import java.io.*;import java.util.UUID;

public interface DownloadBackgroundJobLogUseCase{
    void writeCsv(UUID jobId,OutputStream outputStream)throws IOException;
}
