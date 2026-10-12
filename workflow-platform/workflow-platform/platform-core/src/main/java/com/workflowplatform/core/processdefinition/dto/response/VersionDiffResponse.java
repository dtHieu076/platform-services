package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;

public record VersionDiffResponse(
    int fromVersion,
    int toVersion,
    List<String> addedElements,
    List<String> removedElements,
    List<String> modifiedElements,
    List<String> sequenceFlowChanges) {

  public VersionDiffResponse {
    addedElements = addedElements == null ? List.of() : List.copyOf(addedElements);
    removedElements = removedElements == null ? List.of() : List.copyOf(removedElements);
    modifiedElements = modifiedElements == null ? List.of() : List.copyOf(modifiedElements);
    sequenceFlowChanges =
        sequenceFlowChanges == null ? List.of() : List.copyOf(sequenceFlowChanges);
  }
}
