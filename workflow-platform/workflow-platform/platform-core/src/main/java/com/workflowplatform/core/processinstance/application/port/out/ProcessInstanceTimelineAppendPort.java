package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import java.util.UUID;

/**
 * Outbound port ghi event vào timeline. Được inject vào: - Core handlers (start / suspend / resume
 * / terminate / moveToken / overrideVariable) - Zeebe export handlers (ProcessInstance, Job,
 * Incident, UserTask)
 *
 * <p>Idempotent theo (processInstanceId, zeebePosition) khi zeebePosition != null.
 *
 * @return UUID của event vừa ghi, hoặc null nếu bị skip do trùng.
 */
public interface ProcessInstanceTimelineAppendPort {
  UUID append(AppendTimelineEventCommand command);
}
