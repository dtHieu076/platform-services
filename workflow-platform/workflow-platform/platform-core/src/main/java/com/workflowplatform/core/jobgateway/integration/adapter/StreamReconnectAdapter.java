package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.session.StreamLifecycleManager;
import com.workflowplatform.core.shared.port.WorkflowEngineReconnectPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class StreamReconnectAdapter implements WorkflowEngineReconnectPort {

  private final StreamLifecycleManager streamLifecycle;

  @Override
  public void forceReconnectAll(String reason) {
    streamLifecycle.forceReconnectAll(reason);
  }
}
