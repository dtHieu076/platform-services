package com.workflowplatform.core.processdefinition.domain.valueobject;

public enum DeploySource { MANUAL, CICD; public static DeploySource from(String v) { return v == null ? MANUAL : valueOf(v.trim().toUpperCase(java.util.Locale.ROOT)); } }
