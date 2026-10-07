package com.workflowplatform.core.processinstance.interfaces.rest.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListProcessInstancesRequest(
    Integer page,
    Integer pageSize,
    List<String> status,
    UUID processDefinitionId,
    String processKey,
    String businessKey,
    UUID startedByServiceId,
    Instant startedAfter,
    Instant startedBefore,
    Boolean hasIncident,
    String sortBy,
    String sortDir) {
  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final String DEFAULT_SORT_BY = "startTime";
  public static final String DEFAULT_SORT_DIR = "desc";
}
