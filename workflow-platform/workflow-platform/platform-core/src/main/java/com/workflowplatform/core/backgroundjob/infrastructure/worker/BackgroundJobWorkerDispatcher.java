package com.workflowplatform.core.backgroundjob.infrastructure.worker;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class BackgroundJobWorkerDispatcher {

  private final List<BackgroundJobWorker> workers;

  public void pollAll() {
    workers.forEach(BackgroundJobWorker::poll);
  }
}
