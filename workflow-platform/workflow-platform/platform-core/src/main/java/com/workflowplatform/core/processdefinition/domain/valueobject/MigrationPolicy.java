package com.workflowplatform.core.processdefinition.domain.valueobject;

public enum MigrationPolicy { KEEP_OLD, MIGRATE; public static MigrationPolicy from(String v) { return v == null || v.isBlank() ? KEEP_OLD : valueOf(v.trim().toUpperCase(java.util.Locale.ROOT)); } }
