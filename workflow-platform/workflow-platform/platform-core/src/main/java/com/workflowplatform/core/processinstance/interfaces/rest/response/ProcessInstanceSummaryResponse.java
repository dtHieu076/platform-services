package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceSummaryResponse(
    UUID id, String status, int activeElementsCount, int openIncidentsCount, Instant endTime) {}
