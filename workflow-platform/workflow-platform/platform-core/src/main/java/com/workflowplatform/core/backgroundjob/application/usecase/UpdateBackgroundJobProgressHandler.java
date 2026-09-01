package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.command.UpdateBackgroundJobProgressCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.UpdateBackgroundJobProgressUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobProgressPort;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobQueryPort;
import com.workflowplatform.core.backgroundjob.application.query.GetBackgroundJobQuery;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;

public final class UpdateBackgroundJobProgressHandler implements UpdateBackgroundJobProgressUseCase {
    private final BackgroundJobProgressPort progress;
    private final BackgroundJobQueryPort query;
    public UpdateBackgroundJobProgressHandler(BackgroundJobProgressPort progress, BackgroundJobQueryPort query) { this.progress = progress; this.query = query; }
    public BackgroundJobDetails execute(UpdateBackgroundJobProgressCommand input) { return query.get(new GetBackgroundJobQuery(input.jobId())); }
}
