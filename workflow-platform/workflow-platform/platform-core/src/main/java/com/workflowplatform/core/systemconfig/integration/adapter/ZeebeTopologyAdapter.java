package com.workflowplatform.core.systemconfig.integration.adapter;

import com.workflowplatform.core.systemconfig.integration.ZeebeTopologyPort;
import org.springframework.stereotype.Component;

@Component
public class ZeebeTopologyAdapter implements ZeebeTopologyPort {

  @Override
  public ConnectionCheckResult check() {
    // Code cũ giữ nguyên — placeholder trả success
    return new ConnectionCheckResult(true, null, 0L);
  }
}
