package com.workflowplatform.sdk.worker.context.redaction;

import java.util.List;

public final class CompositeLogRedactor implements LogRedactor {

  private final List<LogRedactor> chain;

  public CompositeLogRedactor(List<LogRedactor> chain) {
    this.chain = chain == null ? List.of() : List.copyOf(chain);
  }

  public static CompositeLogRedactor of(LogRedactor... redactors) {
    return new CompositeLogRedactor(List.of(redactors));
  }

  @Override
  public String redact(String line) {
    String current = line;
    for (LogRedactor r : chain) {
      if (current == null) return null;
      current = r.redact(current);
    }
    return current;
  }
}
