package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import java.util.UUID;

public interface ProcessInstanceTimelineAppendPort {
  UUID append(AppendTimelineEventCommand command);
}
