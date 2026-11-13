package com.workflowplatform.core.selfhealing.api.dto.response;

import java.util.List;

public record FullPatchResponse(
    boolean success,
    String newBpmnXml,
    List<AppliedFix> appliedFixes,
    List<PendingFix> pendingFixes,
    String error) {

  public FullPatchResponse {
    appliedFixes = appliedFixes == null ? List.of() : List.copyOf(appliedFixes);
    pendingFixes = pendingFixes == null ? List.of() : List.copyOf(pendingFixes);
  }

  public static FullPatchResponse ok(
      String xml, List<AppliedFix> applied, List<PendingFix> pending) {
    return new FullPatchResponse(true, xml, applied, pending, null);
  }

  public static FullPatchResponse fail(String error) {
    return new FullPatchResponse(false, null, List.of(), List.of(), error);
  }

  public record AppliedFix(String findingId, String title) {}

  public record PendingFix(
      String findingId,
      String title,
      String severity,
      boolean canAutoPatch,
      String suggestedPatch) {}
}
