package com.workflowplatform.sdk.worker;

public interface JobWorker extends AutoCloseable {

  boolean isRunning();

  @Override
  void close();
}
