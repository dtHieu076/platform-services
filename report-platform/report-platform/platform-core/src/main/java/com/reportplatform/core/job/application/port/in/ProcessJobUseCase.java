package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.command.ProcessJobCommand;

/** Cho async consumer — chạy full pipeline resolve → render → complete. */
public interface ProcessJobUseCase {
    void execute(ProcessJobCommand command);
}
