package com.workflowplatform.core.processdefinition.application.view;

public record VersionDiffView(int fromVersion, int toVersion, java.util.List<String> addedElements, java.util.List<String> removedElements, java.util.List<String> modifiedElements, java.util.List<String> sequenceFlowChanges) {}
