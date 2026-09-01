package com.workflowplatform.core.backgroundjob.infrastructure.worker;

import java.util.List;

public final class BackgroundJobWorkerDispatcher {
    private final List<BackgroundJobWorker> workers;
    public BackgroundJobWorkerDispatcher(List<BackgroundJobWorker> workers){this.workers=workers;}
    public void pollAll(){workers.forEach(BackgroundJobWorker::poll);}
}
