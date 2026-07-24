package com.workflowplatform.core.infrastructure.zeebe.dto;

import java.time.Instant;
import java.util.Map;

/** One job returned by a Zeebe ActivateJobsCommand. */
public record ActivatedJobResult(long jobKey, String type, long processInstanceKey, String bpmnProcessId,
                                  String elementId, String elementName, long elementInstanceKey,
                                  Map<String, Object> variables, Instant deadline, int retries) {}
