package com.workflowplatform.core.backgroundjob.infrastructure.worker;

import org.springframework.stereotype.Component;

@Component
public interface BackgroundJobWorker {
  void poll();
}
