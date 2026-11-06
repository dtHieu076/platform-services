package com.workflowplatform.sdk.worker.context.redaction;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class RegexLogRedactor implements LogRedactor {

  private static final List<Rule> DEFAULT_RULES =
      List.of(
          new Rule(Pattern.compile("(?i)(password\\s*=\\s*)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(passwd\\s*=\\s*)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(token\\s*=\\s*)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(api[_-]?key\\s*=\\s*)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(secret\\s*=\\s*)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(Bearer\\s+)\\S+"), "$1[REDACTED]"),
          new Rule(Pattern.compile("(?i)(Basic\\s+)[A-Za-z0-9+/=]+"), "$1[REDACTED]"),
          new Rule(
              Pattern.compile(
                  "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----"),
              "[REDACTED_PRIVATE_KEY]"),
          new Rule(Pattern.compile("\\b\\d{13,19}\\b"), "[REDACTED_CC]"),
          new Rule(
              Pattern.compile(
                  "([a-zA-Z0-9._%+-]{1,2})[a-zA-Z0-9._%+-]*@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"),
              "$1***@***"));

  private final List<Rule> rules;

  public RegexLogRedactor() {
    this.rules = DEFAULT_RULES;
  }

  public RegexLogRedactor(List<Pattern> extraPatterns) {
    List<Rule> all = new ArrayList<>(DEFAULT_RULES);
    if (extraPatterns != null) {
      for (Pattern p : extraPatterns) {
        all.add(new Rule(p, "[REDACTED]"));
      }
    }
    this.rules = List.copyOf(all);
  }

  @Override
  public String redact(String line) {
    if (line == null) return null;
    String result = line;
    for (Rule rule : rules) {
      result = rule.pattern().matcher(result).replaceAll(rule.replacement());
    }
    return result;
  }

  private record Rule(Pattern pattern, String replacement) {}
}
