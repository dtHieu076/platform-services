package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Locale;

public enum ProcessInstanceStartedByType { USER, SERVICE, SYSTEM; public static ProcessInstanceStartedByType from(String value) { return value == null ? USER : valueOf(value.trim().toUpperCase(Locale.ROOT)); } }
