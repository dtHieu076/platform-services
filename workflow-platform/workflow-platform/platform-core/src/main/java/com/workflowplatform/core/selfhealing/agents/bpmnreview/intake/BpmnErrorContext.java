package com.workflowplatform.core.selfhealing.agents.bpmnreview.intake;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record BpmnErrorContext(
    String source, List<String> errors, String zeebeError, String parseError, String actorId) {

  /** Cap mỗi error message — engine error có thể là stack trace hàng chục KB. */
  private static final int MAX_ERROR_LENGTH = 2000;

  /** Cap tổng số error items — tránh JSONB phình khi validator trả hàng trăm dòng. */
  private static final int MAX_ERROR_ITEMS = 20;

  public BpmnErrorContext {
    errors = errors == null ? List.of() : List.copyOf(errors);
  }

  public static BpmnErrorContext forValidate(List<String> errors, UUID actorId) {
    return new BpmnErrorContext("VALIDATE", nonBlank(errors), null, null, actorRef(actorId));
  }

  public static BpmnErrorContext forDeploy(String zeebeError, UUID actorId) {
    String msg = normalize(zeebeError);
    List<String> errs = msg == null ? List.of() : List.of(msg);
    return new BpmnErrorContext("ZEEBE_DEPLOY", errs, msg, null, actorRef(actorId));
  }

  public static BpmnErrorContext forSyntax(String parseError, UUID actorId) {
    String msg = normalize(parseError);
    List<String> errs = msg == null ? List.of() : List.of(msg);
    return new BpmnErrorContext("XERCES_PARSE", errs, null, msg, actorRef(actorId));
  }

  public static BpmnErrorContext forWarnings(List<String> warnings, UUID actorId) {
    return new BpmnErrorContext(
        "VALIDATE_WARNING", nonBlank(warnings), null, null, actorRef(actorId));
  }

  public Map<String, Object> toMap() {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("source", source);

    if (errors != null && !errors.isEmpty()) {
      List<String> truncated =
          errors.stream()
              .filter(s -> s != null && !s.isBlank())
              .limit(MAX_ERROR_ITEMS)
              .map(BpmnErrorContext::truncate)
              .toList();
      if (!truncated.isEmpty()) m.put("errors", truncated);
    }
    if (zeebeError != null && !zeebeError.isBlank()) {
      m.put("zeebeError", truncate(zeebeError));
    }
    if (parseError != null && !parseError.isBlank()) {
      m.put("parseError", truncate(parseError));
    }
    if (actorId != null) m.put("actorId", actorId);
    return m;
  }

  @SuppressWarnings("unchecked")
  public static BpmnErrorContext fromMap(Map<String, Object> m) {
    if (m == null || m.isEmpty()) return null;
    Object rawErrors = m.get("errors");
    List<String> errors =
        rawErrors instanceof List<?> l
            ? l.stream().map(String::valueOf).filter(s -> !s.isBlank()).toList()
            : List.of();
    return new BpmnErrorContext(
        str(m.get("source")),
        errors,
        str(m.get("zeebeError")),
        str(m.get("parseError")),
        str(m.get("actorId")));
  }

  // ── helpers ──

  private static List<String> nonBlank(List<String> in) {
    if (in == null) return List.of();
    return in.stream().filter(s -> s != null && !s.isBlank()).toList();
  }

  private static String normalize(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private static String truncate(String s) {
    if (s == null) return "";
    return s.length() > MAX_ERROR_LENGTH ? s.substring(0, MAX_ERROR_LENGTH) + "…" : s;
  }

  private static String actorRef(UUID actorId) {
    return actorId == null ? "SYSTEM" : actorId.toString();
  }

  private static String str(Object v) {
    return v == null ? null : String.valueOf(v);
  }
}
