package com.workflowplatform.core.bpmnevent.application.mapper;

import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public final class BroadcastSignalViewMapper {
  public BroadcastSignalView toView(Instant broadcastedAt) {
    return new BroadcastSignalView(broadcastedAt);
  }
}
