package com.workflowplatform.sdk.worker.context.redaction;

public interface LogRedactor {

  String redact(String line);

  static LogRedactor noop() {
    return line -> line;
  }
}
