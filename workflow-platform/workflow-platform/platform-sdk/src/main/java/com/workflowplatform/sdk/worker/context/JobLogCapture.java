package com.workflowplatform.sdk.worker.context;

public final class JobLogCapture {

  private JobLogCapture() {}

  public static void trace(String msg) {
    JobContext.current().ifPresent(c -> c.recordTrace(msg));
  }

  public static void debug(String msg) {
    JobContext.current().ifPresent(c -> c.recordDebug(msg));
  }

  public static void info(String msg) {
    JobContext.current().ifPresent(c -> c.recordInfo(msg));
  }

  public static void warn(String msg) {
    JobContext.current().ifPresent(c -> c.recordWarn(msg));
  }

  public static void error(String msg) {
    JobContext.current().ifPresent(c -> c.recordError(msg));
  }

  public static void error(String msg, Throwable t) {
    JobContext.current().ifPresent(c -> c.recordError(msg, t));
  }
}
