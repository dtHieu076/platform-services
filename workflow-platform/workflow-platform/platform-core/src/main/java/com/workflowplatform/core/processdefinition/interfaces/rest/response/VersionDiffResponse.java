package com.workflowplatform.core.processdefinition.interfaces.rest.response;

public record VersionDiffResponse(int fromVersion, int toVersion, java.util.List<String> addedElements, java.util.List<String> removedElements, java.util.List<String> modifiedElements, java.util.List<String> sequenceFlowChanges) {}
